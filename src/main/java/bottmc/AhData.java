package bottmc;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

public final class AhData {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bottclient-ah.json");
    private static AhData instance;

    String apiKey = "";
    int accent = 0xFF35E0E8;
    Set<String> favorites = new HashSet<>();
    Set<String> recent = new LinkedHashSet<>();
    Map<String, Double> targets = new HashMap<>();
    Map<String, List<Double>> history = new HashMap<>();

    static AhData get() {
        if (instance == null) {
            try {
                if (Files.exists(FILE)) instance = new Gson().fromJson(Files.readString(FILE), AhData.class);
            } catch (IOException | RuntimeException e) {
                System.err.println("[BottClient] Could not load auction data: " + e);
            }
            if (instance == null) instance = new AhData();
        }
        return instance;
    }

    void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(this));
        } catch (IOException e) {
            System.err.println("[BottClient] Could not save auction data: " + e);
        }
    }

    void nextAccent() {
        int[] colors = {0xFF35E0E8, 0xFFA66BFF, 0xFFFF4D5E, 0xFF4D8DFF, 0xFFB0B0BC};
        int i = 0;
        while (i < colors.length && colors[i] != accent) i++;
        accent = colors[(i + 1) % colors.length];
        save();
    }

    void observe(String id, double unit) {
        List<Double> list = history.computeIfAbsent(id, k -> new ArrayList<>());
        list.add(unit);
        if (list.size() > 200) list.remove(0);
    }
}
