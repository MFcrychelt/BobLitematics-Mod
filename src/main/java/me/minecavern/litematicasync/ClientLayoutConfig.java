package me.minecavern.litematicasync;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ClientLayoutConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("minecavern_litematica_sync.json");
    private static final ExecutorService SAVE_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "BobLitematics-ConfigIO");
        t.setDaemon(true);
        return t;
    });

    public boolean showButtonsInChat = true;
    public boolean foremanButtonsInChat = false;
    public boolean horizontalLayout = true;
    public int panelX = 8;
    public int panelY = 8;
    public String lastProjectId = "";
    public String lastPlaceholderBlock = "EMERALD_BLOCK";

    private static ClientLayoutConfig instance;

    public static ClientLayoutConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    public static ClientLayoutConfig load() {
        try {
            if (Files.isRegularFile(CONFIG_PATH)) {
                ClientLayoutConfig loaded = GSON.fromJson(Files.readString(CONFIG_PATH), ClientLayoutConfig.class);
                if (loaded != null) return loaded;
            }
        } catch (Exception e) {
            MineCavernLitematicaSyncMod.LOGGER.warn("Не удалось загрузить конфиг HUD-кнопок: {}", e.getMessage());
        }
        ClientLayoutConfig fresh = new ClientLayoutConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        final String snapshot = GSON.toJson(this);
        SAVE_EXECUTOR.execute(() -> {
            try {
                Files.createDirectories(CONFIG_PATH.getParent());
                Files.writeString(CONFIG_PATH, snapshot);
            } catch (Exception e) {
                MineCavernLitematicaSyncMod.LOGGER.warn("Не удалось сохранить конфиг HUD-кнопок: {}", e.getMessage());
            }
        });
    }

    public void resetDefaults() {
        this.showButtonsInChat = true;
        this.foremanButtonsInChat = false;
        this.horizontalLayout = true;
        this.panelX = 8;
        this.panelY = 8;
        save();
    }
}
