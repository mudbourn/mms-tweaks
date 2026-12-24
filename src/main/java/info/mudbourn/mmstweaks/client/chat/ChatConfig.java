package info.mudbourn.mmstweaks.client.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import info.mudbourn.mmstweaks.MmsTweaks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChatConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(MmsTweaks.MOD_ID);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static @Nullable ChatConfig current;

    public Time time = new Time();
    public Counter counter = new Counter();
    public Boundary boundary = new Boundary();
    public Log log = new Log();
    public Layout layout = new Layout();
    public Menu menu = new Menu();
    public Search search = new Search();
    public Heads heads = new Heads();
    public Animation animation = new Animation();
    public Safety safety = new Safety();

    // Sections //
        public static final class Time {

            public boolean enabled = true;
            public String format = "HH:mm:ss";
            public String wrap = "[$]";
            public String color = "#FF55FF";
            public boolean hover = true;
            public String hoverFormat = "MM/dd/yyyy";
            public String hoverWrap = "$";
            public String hoverColor = "#FFFFFF";
        }

        public static final class Counter {

            public boolean enabled = true;
            public String format = "&8(&7x&r$&8)";
            public String color = "#FFFF55";
            public boolean compactChat;
            public int compactDistance;
            public boolean checkStyle;
        }

        public static final class Boundary {

            public boolean enabled = true;
            public String format = "&8[&r$&8]";
            public String color = "#55FFFF";
        }

        public static final class Log {

            public boolean enabled = true;
            public int maxMessages = 16384;
            public boolean vanillaClearing;
            public boolean hidePacket = true;
            public boolean messageDrafting;
        }

        public static final class Layout {

            public boolean dynamicShift = true;
            public int width;
            public int height;
            public int shift;
        }

        public static final class Menu {

            public boolean contextMenu = true;
            public boolean deletionWarning = true;
            public boolean deletionSizzle = true;
            public String outlineColor = "#55FFFF";
            public String replyFormat = "/msg $ ";
            public String timeFormat = "HH:mm:ss MM/dd/yyyy";
        }

        public static final class Search {

            public boolean enabled = true;
            public boolean drafting = true;
            public boolean prefix;
            public boolean emptyShowsFull;
            public boolean caseSensitive = true;
            public boolean regex;
        }

        public static final class Heads {

            public boolean enabled = true;
            public HeadPosition position = HeadPosition.BEFORE_NAME;
            public boolean offsetNonPlayerText = true;
            public boolean shadow = true;
            public int rightPadding = 1;
            public float threeDeeNess;
            public SenderDetection senderDetection = SenderDetection.UUID_AND_HEURISTIC;
            public boolean smartHeuristics = true;
            public boolean handleSystemMessages = true;
            public boolean detectNameAliases = true;
            public Map<String, String> nameAliases = new LinkedHashMap<>();
        }

        public static final class Animation {

            public boolean messages = true;
            public int messageMillis = 150;
            public boolean opacity = true;
            public boolean removeIndicator = true;
            public boolean textField = true;
            public int textFieldMillis = 170;
        }

        public static final class Safety {

            public SigningMode signingMode = SigningMode.ON_DEMAND;
            public Map<String, SigningMode> servers = new LinkedHashMap<>();
            public boolean showServerSafety = true;
            public boolean hideInsecureIndicators = true;
            public boolean hideModifiedIndicators;
            public boolean hideSystemIndicators = true;
            public boolean hideSigningRequestMessage = true;
            public boolean alwaysHideReportButton;
        }
    // END Sections //

    // Choices //
        public enum HeadPosition {
            BEFORE_NAME,
            BEFORE_LINE
        }

        public enum SenderDetection {
            UUID_ONLY,
            HEURISTIC_ONLY,
            UUID_AND_HEURISTIC
        }

        public enum SigningMode {
            DEFAULT,
            NEVER,
            ALWAYS,
            PROMPT,
            ON_DEMAND
        }
    // END Choices //

    public static ChatConfig get() {
        if (current == null) {
            load();
        }
        return current;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("mms_tweaks").resolve("chat.json");
    }

    public static boolean load() {
        Path file = path();
        ChatConfig loaded = null;
        if (Files.exists(file)) {
            try {
                JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                dropNulls(root);
                loaded = GSON.fromJson(
                    root,
                    ChatConfig.class
                );
            } catch (IOException | RuntimeException e) {
                LOGGER.error(
                    "Could not read {}, using defaults",
                    file,
                    e
                );
                setAside(file);
                current = new ChatConfig();
                return false;
            }
        }
        current = loaded == null
            ? new ChatConfig()
            : loaded;
        current.fillGaps();
        save();
        return true;
    }

    private static void setAside(Path file) {
        try {
            Files.move(
                file,
                file.resolveSibling(file.getFileName() + ".broken"),
                StandardCopyOption.REPLACE_EXISTING
            );
        } catch (IOException e) {
            LOGGER.error(
                "Could not move {} aside",
                file,
                e
            );
        }
    }

    public static void save() {
        Path file = path();
        try {
            Files.createDirectories(file.getParent());

            Files.writeString(
                file,
                GSON.toJson(get())
            );
        } catch (IOException e) {
            LOGGER.error(
                "Could not write {}",
                file,
                e
            );
        }
    }

    public static int color(
        String value,
        int fallback
    ) {
        return TextColor.parseColor(value)
            .result()
            .map(TextColor::getValue)
            .orElse(fallback);
    }

    private static void dropNulls(JsonObject object) {
        object.entrySet().removeIf(entry -> entry.getValue().isJsonNull());
        for (JsonElement value : object.asMap().values()) {
            if (value instanceof JsonObject child) {
                dropNulls(child);
            }
        }
    }

    private void fillGaps() {
        if (heads.position == null) {
            heads.position = HeadPosition.BEFORE_NAME;
        }
        if (heads.senderDetection == null) {
            heads.senderDetection = SenderDetection.UUID_AND_HEURISTIC;
        }
        if (safety.signingMode == null) {
            safety.signingMode = SigningMode.ON_DEMAND;
        }
        safety.servers.values().removeIf(mode -> mode == null);
    }
}
