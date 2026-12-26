package bottmc;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bottclient.json");

    private record Saved(boolean enabled, int x, int y) {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Map<String, Saved> data = new Gson().fromJson(Files.readString(FILE), new TypeToken<Map<String, Saved>>() {}.getType());
            if (data == null) return;
            for (Module m : Modules.ALL) {
                Saved s = data.get(m.name);
                if (s == null) continue;
                m.enabled = s.enabled();
                m.x = s.x();
                m.y = s.y();
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[BottClient] Could not load config: " + e);
        }
    }

    public static void save() {
        Map<String, Saved> data = new LinkedHashMap<>();
        for (Module m : Modules.ALL) data.put(m.name, new Saved(m.enabled, m.x, m.y));
        try {
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (IOException e) {
            System.err.println("[BottClient] Could not save config: " + e);
        }
    }
}
