package bottmc;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Modules {
    public static final List<Module> ALL = List.of(
        new Module("FPS", "Performance", 6, mc -> "FPS " + mc.getFps()),
        new Module("Ping", "HUD", 20, Modules::ping),
        new Module("Coordinates", "HUD", 34, mc -> "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()),
        new Module("Direction", "HUD", 48, mc -> "Facing " + mc.player.getDirection().getName()),
        new Module("Totems", "Combat", 62, mc -> "Totems " + count(mc, Items.TOTEM_OF_UNDYING)),
        new Module("Crystals", "Combat", 76, mc -> "Crystals " + count(mc, Items.END_CRYSTAL)),
        new Module("Obsidian", "Combat", 90, mc -> "Obsidian " + count(mc, Items.OBSIDIAN)),
        new Module("Armor", "HUD", 104, Modules::armor),
        new Module("Memory", "Performance", 118, mc -> { var r = Runtime.getRuntime(); return "RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB"; }),
        new Module("Keystrokes", "Combat", 132, mc -> "Keys " + key(mc.options.keyUp, "W") + key(mc.options.keyLeft, "A") + key(mc.options.keyDown, "S") + key(mc.options.keyRight, "D") + key(mc.options.keyJump, " SPACE")),
        new Module("Session time", "HUD", 146, mc -> { long s = (System.currentTimeMillis() - Modules.START) / 1000; return String.format("Session %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60); }),
        new Module("Anchors", "Combat", 160, mc -> "Anchors " + count(mc, Items.RESPAWN_ANCHOR)),
        new Module("Glowstone", "Combat", 174, mc -> "Glowstone " + count(mc, Items.GLOWSTONE)),
        new Module("Potion effects", "HUD", 188, mc -> String.join(", ", mc.player.getActiveEffects().stream().map(e -> e.getEffect().value().getDisplayName().getString() + " " + e.getDuration() / 20 + "s").toList())),
        new Module("Low health", "Combat", 202, mc -> mc.player.getHealth() <= 8 ? "LOW HEALTH" : ""),
        new Module("Held durability", "HUD", 216, mc -> { ItemStack s = mc.player.getMainHandItem(); return s.isDamageableItem() ? "Tool " + (s.getMaxDamage() - s.getDamageValue()) : ""; }),
        new Module("Deaths", "HUD", 230, mc -> "Session deaths " + Extras.deaths),
        new Module("Shulkers", "HUD", 244, mc -> { var inv = mc.player.getInventory(); int n = 0; for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).getItem().toString().endsWith("shulker_box")) n += inv.getItem(i).getCount(); return "Shulkers " + n; }),
        new Module("Fullbright", "Visuals", 0, mc -> ""),
        new Module("Crosshair", "Visuals", 0, mc -> ""),
        new Module("Chat timestamps", "Visuals", 0, mc -> ""));

    static {
        for (Module m : ALL) if (m.category.equals("Visuals")) m.enabled = false;
    }

    static boolean on(String name) {
        return ALL.stream().anyMatch(m -> m.name.equals(name) && m.enabled);
    }

    private static final long START = System.currentTimeMillis();

    private static String key(net.minecraft.client.KeyMapping k, String label) {
        return k.isDown() ? label : "";
    }

    private static String ping(Minecraft mc) {
        var connection = mc.getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(mc.player.getUUID());
        return info == null ? "Ping -" : "Ping " + info.getLatency() + " ms";
    }

    private static int count(Minecraft mc, Item item) {
        var inventory = mc.player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static String armor(Minecraft mc) {
        StringBuilder out = new StringBuilder("Armor");
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = mc.player.getItemBySlot(slot);
            out.append(' ').append(s.isDamageableItem() ? String.valueOf(s.getMaxDamage() - s.getDamageValue()) : "-");
        }
        return out.toString();
    }
}
