package info.mudbourn.mmstweaks.client.chat;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import info.mudbourn.mmstweaks.MmsTweaks;
import info.mudbourn.mmstweaks.mixin.chat.ChatComponentAccessor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.ArrayListDeque;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChatLog {

    private static final Logger LOGGER = LoggerFactory.getLogger(MmsTweaks.MOD_ID);
    private static final int PER_TICK = 250;
    private static final int BACKDATE = 1000;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(
        Thread.ofPlatform()
            .daemon()
            .name("mms-tweaks-chatlog")
            .factory()
    );
    private static final List<JsonElement> PENDING = new ArrayList<>();
    private static final List<JsonElement> CLEARED = new ArrayList<>();
    private static final List<String> CLEARED_HISTORY = new ArrayList<>();

    private static int preloaded;
    private static boolean started;
    private static boolean loaded;
    private static boolean dirty;
    private static boolean discardSaved;
    private static boolean focused = true;

    private record Saved(
        List<JsonElement> messages,
        List<String> history
    ) {
    }

    private ChatLog() {
    }

    public static void register() {
        ChatSafety.register();

        ClientPlayConnectionEvents.JOIN.register(
            (handler, sender, client) -> join(client)
        );
        ClientPlayConnectionEvents.DISCONNECT.register(
            (handler, client) -> client.execute(ChatLog::save)
        );
        ClientLifecycleEvents.CLIENT_STOPPING.register(
            client -> stop()
        );
        ClientTickEvents.END_CLIENT_TICK.register(ChatLog::tick);
        ScreenEvents.AFTER_INIT.register(
            (client, screen, width, height) -> {
                if (screen instanceof PauseScreen) {
                    save();
                }
            }
        );
    }

    public static JsonElement encode(Component plain) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        DynamicOps<JsonElement> ops = connection == null
            ? JsonOps.INSTANCE
            : connection.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        return ComponentSerialization.CODEC
            .encodeStart(
                ops,
                plain
            )
            .result()
            .orElseGet(() -> ComponentSerialization.CODEC
                .encodeStart(
                    JsonOps.INSTANCE,
                    Component.literal(plain.getString())
                )
                .getOrThrow());
    }

    public static void markDirty() {
        dirty = true;
    }

    public static void archive() {
        JsonObject root = snapshot();
        CLEARED.clear();
        root.getAsJsonArray("messages").forEach(CLEARED::add);
        CLEARED_HISTORY.clear();
        root.getAsJsonArray("history").forEach(entry -> CLEARED_HISTORY.add(entry.getAsString()));
        PENDING.clear();
        dirty = true;
        save();
    }

    public static void clear() {
        PENDING.clear();
        CLEARED.clear();
        CLEARED_HISTORY.clear();
        Minecraft.getInstance().gui.hud.getChat().getRecentChat().clear();
        discardSaved = !loaded;
        dirty = true;
    }

    private static Path path() {
        return Minecraft.getInstance().gameDirectory
            .toPath()
            .resolve("logs")
            .resolve("chatlog.json");
    }

    private static void join(Minecraft client) {
        ChatComponentAccessor chat = ChatPipeline.chat();
        boolean history = !chat.mmsTweaks$all().isEmpty() || !PENDING.isEmpty();
        if (!started && ChatConfig.get().log.enabled) {
            started = true;
            Path file = path();
            if (Files.exists(file)) {
                history = true;
                preloaded = client.gui.hud.getChat().getRecentChat().size();
                CompletableFuture
                    .supplyAsync(
                        () -> read(file),
                        IO
                    )
                    .thenAccept(saved -> client.execute(() -> accept(saved)));
            } else {
                loaded = true;
            }
        }
        if (history) {
            ChatBoundary.add();
        }
    }

    private static Saved read(Path file) {
        List<JsonElement> messages = new ArrayList<>();
        List<String> history = new ArrayList<>();
        try {
            JsonObject root = JsonParser
                .parseString(Files.readString(
                    file,
                    StandardCharsets.UTF_8
                ))
                .getAsJsonObject();
            array(
                root,
                "messages"
            ).forEach(messages::add);
            for (JsonElement entry : array(
                root,
                "history"
            )) {
                if (entry instanceof JsonPrimitive text && text.isString()) {
                    history.add(text.getAsString());
                }
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error(
                "Could not read {}",
                file,
                e
            );
            setAside(file);
            return new Saved(
                List.of(),
                List.of()
            );
        }
        return new Saved(
            messages,
            history
        );
    }

    private static JsonArray array(
        JsonObject root,
        String key
    ) {
        return root.get(key) instanceof JsonArray array
            ? array
            : new JsonArray();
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
                "Could not move {}",
                file,
                e
            );
        }
    }

    private static void accept(Saved saved) {
        loaded = true;
        if (discardSaved) {
            return;
        }
        PENDING.addAll(saved.messages());
        ArrayListDeque<String> recent = Minecraft.getInstance().gui.hud.getChat().getRecentChat();
        if (!saved.history().isEmpty()) {
            for (int i = 0; i < preloaded && !recent.isEmpty(); i++) {
                recent.removeFirst();
            }
        }
        for (int i = saved.history().size() - 1; i >= 0; i--) {
            recent.addFirst(saved.history().get(i));
        }
        while (recent.size() > ChatPipeline.limit()) {
            recent.removeFirst();
        }
    }

    private static void tick(Minecraft client) {
        ChatBoundary.tick(client);
        ChatSearch.tick();
        boolean active = client.isWindowActive();
        if (focused && !active) {
            save();
        }
        focused = active;
        restore(client);
    }

    private static void restore(Minecraft client) {
        ClientPacketListener connection = client.getConnection();
        if (PENDING.isEmpty() || connection == null) {
            return;
        }
        DynamicOps<JsonElement> ops = connection.registryAccess()
            .createSerializationContext(JsonOps.INSTANCE);
        int time = client.gui.hud.getGuiTicks() - BACKDATE;
        for (int i = 0; i < PER_TICK && !PENDING.isEmpty(); i++) {
            if (ChatPipeline.chat().mmsTweaks$all().size() >= ChatPipeline.limit()) {
                PENDING.clear();
                break;
            }
            JsonElement json = PENDING.removeLast();
            ComponentSerialization.CODEC
                .parse(
                    ops,
                    json
                )
                .result()
                .ifPresent(plain -> ChatPipeline.append(
                    plain,
                    json,
                    time
                ));
        }
    }

    private static void save() {
        if (!ChatConfig.get().log.enabled || !loaded || !dirty || IO.isShutdown()) {
            return;
        }
        dirty = false;
        JsonObject root = snapshot();
        Path file = path();
        IO.execute(() -> write(
            file,
            root
        ));
    }

    private static void stop() {
        save();
        IO.close();
    }

    private static JsonObject snapshot() {
        JsonArray messages = new JsonArray();
        CLEARED.forEach(messages::add);
        PENDING.forEach(messages::add);
        List<GuiMessage> all = ChatPipeline.chat().mmsTweaks$all();
        for (int i = all.size() - 1; i >= 0; i--) {
            ChatLine line = ChatLineHolder.of(all.get(i));
            if (line != null) {
                messages.add(line.encoded());
            }
        }
        while (messages.size() > ChatPipeline.limit()) {
            messages.remove(0);
        }
        JsonArray history = new JsonArray();
        CLEARED_HISTORY.forEach(history::add);
        Minecraft.getInstance().gui.hud.getChat()
            .getRecentChat()
            .forEach(history::add);
        JsonObject root = new JsonObject();
        root.add(
            "messages",
            messages
        );
        root.add(
            "history",
            history
        );
        return root;
    }

    private static void write(
        Path file,
        JsonObject root
    ) {
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(
                temp,
                new Gson().toJson(root),
                StandardCharsets.UTF_8
            );
            Files.move(
                temp,
                file,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            );
        } catch (IOException | RuntimeException e) {
            LOGGER.error(
                "Could not write {}",
                file,
                e
            );
            Minecraft.getInstance().execute(ChatLog::markDirty);
        }
    }
}
