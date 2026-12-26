package bottmc;

import com.mojang.blaze3d.platform.InputConstants;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class Extras {
    static int deaths;
    private static boolean wasDead, gaveVision, warned;
    private static Integer oldFov;
    private static int profile = -1, noticeTicks;
    private static String notice = "";
    private static final String[] PROFILES = {"Max FPS", "Balanced", "Quality"};

    static void register() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bottclient", "extras"));
        KeyMapping zoom = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bottclient.zoom", InputConstants.KEY_C, category));
        KeyMapping copy = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bottclient.coords", InputConstants.KEY_N, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) {
                gaveVision = false;
                return;
            }
            if (zoom.isDown() && oldFov == null) {
                oldFov = mc.options.fov().get();
                mc.options.fov().set(30);
            } else if (!zoom.isDown() && oldFov != null) {
                mc.options.fov().set(oldFov);
                oldFov = null;
            }
            while (copy.consumeClick()) {
                mc.keyboardHandler.setClipboard(mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
                notify("Coordinates copied");
            }
            boolean bright = Modules.on("Fullbright");
            if (bright && !mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
                gaveVision = true;
            } else if (!bright && gaveVision) {
                mc.player.removeEffect(MobEffects.NIGHT_VISION);
                gaveVision = false;
            }
            boolean dead = mc.player.isDeadOrDying();
            if (dead && !wasDead) deaths++;
            wasDead = dead;
            var held = mc.player.getMainHandItem();
            boolean low = held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() < held.getMaxDamage() / 10;
            if (low && !warned) notify("Low durability");
            warned = low;
            if (noticeTicks > 0) noticeTicks--;
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bottclient", "extras"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            int accent = AhData.get().accent;
            if (Modules.on("Crosshair")) {
                int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
                g.fill(x - 4, y, x + 5, y + 1, accent);
                g.fill(x, y - 4, x + 1, y + 5, accent);
            }
            if (noticeTicks > 0) {
                int x = g.guiWidth() - mc.font.width(notice) - 12;
                g.fill(x - 6, 8, g.guiWidth() - 6, 24, 0xE0101014);
                g.text(mc.font, notice, x, 12, accent);
            }
        });

        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> overlay || !Modules.on("Chat timestamps")
            ? message
            : Component.literal("[" + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + "] ").append(message));
    }

    static void notify(String text) {
        notice = text;
        noticeTicks = 60;
    }

    static String profileName() {
        return profile < 0 ? "FPS profile" : PROFILES[profile];
    }

    static void nextProfile(Minecraft mc) {
        profile = (profile + 1) % PROFILES.length;
        mc.options.renderDistance().set(new int[] {6, 10, 16}[profile]);
        mc.options.entityShadows().set(profile > 0);
        mc.options.entityDistanceScaling().set(new double[] {0.5, 1.0, 1.5}[profile]);
        mc.options.save();
    }
}
