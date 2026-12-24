package info.mudbourn.mmstweaks.playerlist;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PlayerListConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("mms_tweaks");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String TITLE = "MMS Live";
    private static final String DEFAULT_STYLE = "default";
    private static PlayerListConfig current = new PlayerListConfig();

    public String title = TITLE;
    public String defaultStyle = DEFAULT_STYLE;
    public boolean showInSingleplayer = true;
    public Map<String, PlayerListStyle> styles = builtIn();

    public static PlayerListConfig get() {
        return current;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("mms_tweaks").resolve("playerlist.json");
    }

    public PlayerListStyle style(String id) {
        PlayerListStyle style = styles.get(id);
        return style == null
            ? styles.get(defaultStyle)
            : style;
    }

    public static boolean load() {
        Path file = path();
        boolean readable = true;
        PlayerListConfig loaded = null;
        if (Files.exists(file)) {
            try {
                loaded = GSON.fromJson(
                    Files.readString(file),
                    PlayerListConfig.class
                );
            } catch (IOException | RuntimeException e) {
                readable = false;
                LOGGER.error(
                    "Could not read {}, using defaults",
                    file,
                    e
                );
            }
        }
        if (loaded == null) {
            loaded = new PlayerListConfig();
        }
        boolean complete = loaded.fillGaps();
        current = loaded;
        if (!readable || !complete) {
            return false;
        }
        try {
            Files.createDirectories(file.getParent());

            Files.writeString(
                file,
                GSON.toJson(loaded)
            );
        } catch (IOException e) {
            LOGGER.error(
                "Could not write {}",
                file,
                e
            );
        }
        return true;
    }

    private boolean fillGaps() {
        if (title == null) {
            title = TITLE;
        }
        if (styles == null) {
            styles = builtIn();
        }
        int before = styles.size();
        styles.entrySet().removeIf(entry -> {
            boolean broken = entry.getValue() == null || !entry.getValue().valid();
            if (broken) {
                LOGGER.error(
                    "Skipping player list style {}, its name, header or footer is broken",
                    entry.getKey()
                );
            }
            return broken;
        });
        boolean complete = styles.size() == before;

        if (styles.isEmpty()) {
            styles = builtIn();
        }
        if (!styles.containsKey(defaultStyle)) {
            defaultStyle = styles.keySet().iterator().next();
        }
        return complete;
    }

    private static Map<String, PlayerListStyle> builtIn() {
        Map<String, PlayerListStyle> styles = new LinkedHashMap<>();
        styles.put(
            DEFAULT_STYLE,
            PlayerListStyle.standard()
        );
        styles.put(
            "animated",
            PlayerListStyle.animated()
        );
        return styles;
    }
}
