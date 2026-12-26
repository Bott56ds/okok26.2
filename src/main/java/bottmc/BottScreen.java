package bottmc;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/** BOTT CLIENT main menu and pause menu. */
public final class BottScreen extends Screen {
    private static Screen vanilla;
    private final boolean pause;
    private int row;

    private BottScreen(boolean pause) {
        super(Component.literal("BOTT CLIENT"));
        this.pause = pause;
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Screen current = mc.gui.screen();
            if (current == vanilla) return;
            if (current instanceof TitleScreen) mc.gui.setScreen(new BottScreen(false));
            else if (current instanceof PauseScreen pauseScreen && pauseScreen.showsPauseMenu()) mc.gui.setScreen(new BottScreen(true));
        });
    }

    @Override
    protected void init() {
        row = height / 2 - 30;
        if (pause) {
            add("Back to game", () -> minecraft.gui.setScreen(null));
            add("BOTT modules", () -> minecraft.gui.setScreen(new MenuScreen()));
            add("Auction House", () -> minecraft.gui.setScreen(new AhScreen()));
            add("Options / Disconnect", () -> open(new PauseScreen(true)));
        } else {
            add("Singleplayer", () -> minecraft.gui.setScreen(new SelectWorldScreen(this)));
            add("Multiplayer", () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)));
            add("BOTT modules", () -> minecraft.gui.setScreen(new MenuScreen()));
            add("Options / more", () -> open(new TitleScreen()));
            add("Quit game", () -> minecraft.stop());
        }
    }

    private void open(Screen screen) {
        vanilla = screen;
        minecraft.gui.setScreen(screen);
    }

    private void add(String label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(width / 2 - 90, row, 180, 20).build());
        row += 24;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        int accent = AhData.get().accent;
        g.fill(0, 0, width, height, pause ? 0xC0101014 : 0xFF101014);
        g.fill(width / 2 - 90, height / 2 - 44, width / 2 + 90, height / 2 - 42, accent);
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f - 76);
        g.pose().scale(3, 3);
        g.centeredText(font, "BOTT", 0, 0, accent);
        g.pose().popMatrix();
        g.centeredText(font, "C L I E N T", width / 2, height / 2 - 56, 0xFFFFFFFF);
        g.text(font, "BOTT CLIENT 0.4.0 by BottMC", 6, height - 14, 0xFF8A8A96);
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return pause;
    }

    @Override
    public boolean isPauseScreen() {
        return pause;
    }
}
