package pl.anarchyauto;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    /** Limit serduszek na serwerze (anarchia = 30). Używane do zakresów suwaków i HUD. */
    public static final int CAP_HEARTS = 30;

    // --- AutoEat ---
    public boolean autoEat = true;
    public int eatStart = 14;          // zacznij jeść gdy głód <= tyle (0-20)
    public int eatUntil = 20;          // jedz aż głód >= tyle (1-20)
    public boolean useOffhand = true;  // jedz z offhand jeśli tam jest jedzenie
    public boolean takeFromInventory = true; // auto wybór jedzenia z EQ
    public boolean allowGapples = false;

    // --- Ucieczka ---
    public boolean escapeEnabled = true;
    public int panicHalf = 8;          // w połówkach serc (8 = 4 serca)
    public int resumeHalf = 40;        // w połówkach serc (40 = 20 serc)
    public float lookYaw = 0f;         // kierunek patrzenia po wyjściu

    // --- Wizualne ---
    public boolean hologram = true;
    public boolean hud = true;

    public static Config I = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("anarchyauto.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                Config c = GSON.fromJson(Files.readString(f), Config.class);
                if (c != null) I = c;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(I));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static final String[] NAMES = {
            "POŁUDNIE", "POŁUDNIOWY ZACHÓD", "ZACHÓD", "PÓŁNOCNY ZACHÓD",
            "PÓŁNOC", "PÓŁNOCNY WSCHÓD", "WSCHÓD", "POŁUDNIOWY WSCHÓD"
    };

    /** yaw 0 = południe, 90 = zachód, 180 = północ, 270 = wschód */
    public static String compass(float yaw) {
        float y = ((yaw % 360f) + 360f) % 360f;
        return NAMES[Math.round(y / 45f) % 8];
    }
}
