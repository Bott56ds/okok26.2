package bottmc;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen {
    private static final String[] TABS = {"All", "Combat", "HUD", "Performance", "Visuals"};
    private String tab = "All", query = "";
    private int left, top, scroll;

    public MenuScreen() {
        super(Component.literal("BOTT CLIENT"));
    }

    @Override
    protected void init() {
        left = width / 2 - 160;
        top = height / 2 - 105;
        EditBox search = new EditBox(font, left + 180, top + 8, 130, 16, Component.literal("Search"));
        search.setValue(query);
        search.setResponder(v -> { query = v.toLowerCase(); scroll = 0; });
        addRenderableWidget(search);
    }

    private List<Module> shown() {
        return Modules.ALL.stream()
            .filter(m -> tab.equals("All") || m.category.equals(tab))
            .filter(m -> m.name.toLowerCase().contains(query))
            .skip(scroll).limit(7).toList();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy), 0, Modules.ALL.size() - 1);
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.fill(left, top, left + 320, top + 210, 0xF2101014);
        g.fill(left, top, left + 320, top + 2, AhData.get().accent);
        g.text(font, "BOTT CLIENT", left + 10, top + 12, 0xFFFFFFFF);
        if (minecraft.getUser().getName().equals("BottMC_YT")) g.text(font, "[OWNER]", left + 82, top + 12, 0xFFFF4444);
        for (int i = 0; i < TABS.length; i++) {
            g.text(font, TABS[i], left + 10, top + 40 + i * 18, TABS[i].equals(tab) ? AhData.get().accent : 0xFF8A8A96);
        }
        int y = top + 34;
        for (Module m : shown()) {
            boolean hover = mouseX >= left + 90 && mouseX < left + 310 && mouseY >= y && mouseY < y + 18;
            g.fill(left + 90, y, left + 310, y + 18, hover ? 0xFF262630 : 0xFF1A1A21);
            g.text(font, m.name, left + 96, y + 5, 0xFFE8E8EE);
            g.fill(left + 282, y + 4, left + 304, y + 14, m.enabled ? AhData.get().accent : 0xFF44444E);
            int knob = m.enabled ? left + 295 : left + 283;
            g.fill(knob, y + 5, knob + 8, y + 13, 0xFFFFFFFF);
            y += 20;
        }
        g.text(font, Extras.profileName(), left + 10, top + 138, 0xFFFFFFFF);
        g.text(font, "Auction House", left + 10, top + 156, 0xFFFFFFFF);
        g.text(font, "Theme colour", left + 10, top + 174, 0xFFFFFFFF);
        g.text(font, "Edit HUD", left + 10, top + 192, 0xFFFFFFFF);
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x(), my = event.y();
        for (int i = 0; i < TABS.length; i++) {
            int y = top + 36 + i * 18;
            if (mx >= left && mx < left + 85 && my >= y && my < y + 16) {
                tab = TABS[i];
                scroll = 0;
                return true;
            }
        }
        int y = top + 34;
        for (Module m : shown()) {
            if (mx >= left + 90 && mx < left + 310 && my >= y && my < y + 18) {
                m.enabled = !m.enabled;
                Config.save();
                return true;
            }
            y += 20;
        }
        if (mx >= left && mx < left + 85 && my >= top + 134 && my < top + 150) {
            Extras.nextProfile(minecraft);
            return true;
        }
        if (mx >= left && mx < left + 85 && my >= top + 152 && my < top + 168) {
            minecraft.gui.setScreen(new AhScreen());
            return true;
        }
        if (mx >= left && mx < left + 85 && my >= top + 170 && my < top + 186) {
            AhData.get().nextAccent();
            return true;
        }
        if (mx >= left && mx < left + 85 && my >= top + 186 && my < top + 206) {
            minecraft.gui.setScreen(new HudEditScreen());
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
