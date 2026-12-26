package bottmc;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class HudEditScreen extends Screen {
    private Module dragging;
    private int offsetX, offsetY;

    public HudEditScreen() {
        super(Component.literal("HUD Editor"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        if (dragging != null) {
            dragging.x = Math.clamp(mouseX - offsetX, 0, width - 40);
            dragging.y = Math.clamp(mouseY - offsetY, 0, height - 10);
        }
        g.centeredText(font, "Drag to move. Esc to save.", width / 2, height / 2, 0xFFFFFFFF);
        for (Module m : Modules.ALL) {
            if (!m.enabled || m.category.equals("Visuals")) continue;
            g.fill(m.x - 3, m.y - 2, m.x + font.width(m.name) + 3, m.y + 10, 0xC0262630);
            g.text(font, m.name, m.x, m.y, 0xFF35E0E8);
        }
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Module m : Modules.ALL) {
            if (m.enabled && !m.category.equals("Visuals") && event.x() >= m.x - 3 && event.x() < m.x + font.width(m.name) + 3
                    && event.y() >= m.y - 2 && event.y() < m.y + 10) {
                dragging = m;
                offsetX = (int) event.x() - m.x;
                offsetY = (int) event.y() - m.y;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
