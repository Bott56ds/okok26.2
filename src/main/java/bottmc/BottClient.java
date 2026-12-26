package bottmc;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class BottClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        Extras.register();
        BottScreen.register();
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bottclient", "main"));
        KeyMapping open = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.bottclient.menu", InputConstants.KEY_RSHIFT, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) mc.gui.setScreen(new MenuScreen());
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bottclient", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.gui.screen() instanceof HudEditScreen) return;
            for (Module m : Modules.ALL) {
                if (!m.enabled) continue;
                String s = m.text.apply(mc);
                if (s.isEmpty()) continue;
                g.fill(m.x - 3, m.y - 2, m.x + mc.font.width(s) + 3, m.y + 10, 0x90101014);
                g.text(mc.font, s, m.x, m.y, AhData.get().accent);
            }
        });
    }
}
