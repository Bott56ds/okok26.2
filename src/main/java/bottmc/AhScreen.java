package bottmc;

import com.google.gson.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class AhScreen extends Screen {
    private record Listing(String id, String name, int count, double price, String seller, long timeLeft) {
        double unit() { return price / Math.max(1, count); }
    }

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final List<Listing> listings = new ArrayList<>();
    private Listing selected;
    private String search = "", status = "Run /api in game, copy the key, press Paste key", target = "", cost = "";
    private int page = 1, sort, scroll;
    private boolean favoritesOnly, recentOnly, loading;
    private String min = "", max = "";

    public AhScreen() {
        super(Component.literal("Auction House"));
    }

    @Override
    protected void init() {
        box(8, 8, 110, "Search", search, v -> search = v);
        button("Refresh", 122, 8, 52, this::fetch);
        button("<", 178, 8, 18, () -> { if (page > 1) { page--; fetch(); } });
        button(">", 198, 8, 18, () -> { page++; fetch(); });
        button("Sort", 220, 8, 34, () -> sort = (sort + 1) % 5);
        button("Favs", 258, 8, 34, () -> { favoritesOnly = !favoritesOnly; scroll = 0; });
        button("Recent", 296, 8, 42, () -> { recentOnly = !recentOnly; scroll = 0; });
        box(240, height - 22, 60, "Min $", min, v -> { min = v; scroll = 0; });
        box(304, height - 22, 60, "Max $", max, v -> { max = v; scroll = 0; });
        button("Paste key", width - 68, 8, 60, () -> {
            AhData.get().apiKey = minecraft.keyboardHandler.getClipboard().trim();
            AhData.get().save();
            status = "Key saved on this PC";
        });
        box(8, height - 22, 80, "Alert price", target, v -> target = v);
        button("Set alert", 92, height - 24, 56, () -> {
            Double value = number(target);
            if (selected != null && value != null) {
                AhData.get().targets.put(selected.id(), value);
                AhData.get().save();
            }
        });
        box(154, height - 22, 80, "Cost each", cost, v -> cost = v);
    }

    private void box(int x, int y, int w, String hint, String value, java.util.function.Consumer<String> change) {
        EditBox box = new EditBox(font, x, y, w, 16, Component.literal(hint));
        box.setHint(Component.literal(hint));
        box.setValue(value);
        box.setResponder(change);
        addRenderableWidget(box);
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 18).build());
    }

    private static Double number(String text) {
        try {
            return Double.parseDouble(text.replace(",", "").trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void fetch() {
        String key = AhData.get().apiKey;
        if (loading || key.isEmpty()) return;
        loading = true;
        status = "Loading page " + page + "...";
        JsonObject body = new JsonObject();
        if (!search.isBlank()) body.addProperty("search", search);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.donutsmp.net/v1/auction/list/" + page))
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(15))
                .method("GET", HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .whenComplete((response, error) -> minecraft.execute(() -> receive(response, error)));
        } catch (IllegalArgumentException e) {
            loading = false;
            status = "That key is not valid. Paste it again";
        }
    }

    private void receive(HttpResponse<String> response, Throwable error) {
        loading = false;
        if (error != null || response.statusCode() != 200) {
            status = error != null ? "Could not reach the API" : "API error " + response.statusCode();
            return;
        }
        try {
            List<Listing> fresh = new ArrayList<>();
            for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("result")) {
                if (element.isJsonNull()) continue;
                JsonObject o = element.getAsJsonObject(), item = o.getAsJsonObject("item");
                String id = item.get("id").getAsString();
                String name = item.has("display_name") ? item.get("display_name").getAsString() : "";
                if (name.isBlank()) name = id.replace("minecraft:", "").replace('_', ' ');
                fresh.add(new Listing(id, name, item.get("count").getAsInt(), o.get("price").getAsDouble(),
                    o.getAsJsonObject("seller").get("name").getAsString(), o.get("time_left").getAsLong()));
            }
            listings.clear();
            listings.addAll(fresh);
            selected = null;
            scroll = 0;
            Map<String, Double> lowest = new HashMap<>();
            for (Listing l : fresh) lowest.merge(l.id(), l.unit(), Math::min);
            lowest.forEach(AhData.get()::observe);
            AhData.get().save();
            long deals = fresh.stream().filter(this::deal).count();
            status = fresh.size() + " listings, page " + page + (deals > 0 ? ", " + deals + " match your alerts" : "");
        } catch (RuntimeException e) {
            status = "Unexpected API reply";
        }
    }

    private boolean deal(Listing l) {
        Double t = AhData.get().targets.get(l.id());
        return t != null && l.unit() <= t;
    }

    private List<Listing> shown() {
        var stream = listings.stream().filter(l -> !favoritesOnly || AhData.get().favorites.contains(l.id()));
        Double lo = number(min), hi = number(max);
        stream = stream.filter(l -> (!recentOnly || AhData.get().recent.contains(l.id()))
            && (lo == null || l.price() >= lo) && (hi == null || l.price() <= hi));
        if (sort == 3) stream = stream.sorted(Comparator.comparingLong(Listing::timeLeft).reversed());
        if (sort == 4) stream = stream.sorted(Comparator.comparingLong(Listing::timeLeft));
        if (sort == 1) stream = stream.sorted(Comparator.comparingDouble(Listing::unit));
        if (sort == 2) stream = stream.sorted(Comparator.comparingDouble(Listing::unit).reversed());
        return stream.toList();
    }

    private int rows() {
        return Math.max(1, (height - 90) / 22);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.fill(0, 0, width, height, 0xF0101014);
        g.text(font, status + new String[] {"", " | cheapest first", " | priciest first", " | newest first", " | oldest first"}[sort], 8, 30, AhData.get().accent);
        List<Listing> list = shown();
        for (int i = 0; i < rows() && i + scroll < list.size(); i++) {
            Listing l = list.get(i + scroll);
            int y = 42 + i * 22;
            g.fill(8, y, width - 8, y + 20, l.equals(selected) ? 0xFF30303C : deal(l) ? 0xFF173A24 : 0xFF1A1A21);
            Identifier id = Identifier.tryParse(l.id());
            if (id != null) g.item(new ItemStack(BuiltInRegistries.ITEM.getValue(id)), 11, y + 2);
            String star = AhData.get().favorites.contains(l.id()) ? "* " : "";
            g.text(font, star + l.count() + "x " + l.name(), 32, y + 2, 0xFFFFFFFF);
            g.text(font, l.seller() + " | " + l.timeLeft() / 3600000 + "h " + l.timeLeft() / 60000 % 60 + "m", 32, y + 11, 0xFF8A8A96);
            String price = String.format("$%,.0f ($%,.1f each)", l.price(), l.unit());
            g.text(font, price, width - 14 - font.width(price), y + 6, AhData.get().accent);
        }
        if (selected != null) {
            var stats = AhData.get().history.getOrDefault(selected.id(), List.of()).stream().mapToDouble(Double::doubleValue).summaryStatistics();
            String info = "Right-click a row to favourite";
            if (stats.getCount() > 0) {
                info = String.format("Seen lows: avg $%,.1f, min $%,.1f, max $%,.1f | %+.0f%% vs avg",
                    stats.getAverage(), stats.getMin(), stats.getMax(), (selected.unit() / stats.getAverage() - 1) * 100);
            }
            g.text(font, info, 8, height - 44, 0xFFE8E8EE);
            Double paid = number(cost);
            if (paid != null && paid > 0) {
                g.text(font, String.format("Sell at this unit price: profit $%,.1f each (%.0f%% margin)",
                    selected.unit() - paid, (selected.unit() - paid) / selected.unit() * 100), 8, height - 34, 0xFFE8E8EE);
            }
        }
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        List<Listing> list = shown();
        int row = (int) Math.floor((event.y() - 42) / 22);
        if (row < 0 || row >= rows() || row + scroll >= list.size()) return false;
        selected = list.get(row + scroll);
        AhData.get().recent.add(selected.id());
        AhData.get().save();
        if (event.button() == 1) {
            Set<String> favorites = AhData.get().favorites;
            if (!favorites.remove(selected.id())) favorites.add(selected.id());
            AhData.get().save();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy), 0, Math.max(0, shown().size() - rows()));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
