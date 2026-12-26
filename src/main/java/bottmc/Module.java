package bottmc;

import java.util.function.Function;
import net.minecraft.client.Minecraft;

public final class Module {
    public final String name, category;
    public final Function<Minecraft, String> text;
    public boolean enabled = true;
    public int x, y;

    public Module(String name, String category, int y, Function<Minecraft, String> text) {
        this.name = name;
        this.category = category;
        this.x = 6;
        this.y = y;
        this.text = text;
    }
}
