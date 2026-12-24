package info.mudbourn.mmstweaks.client.chat;

import info.mudbourn.mmstweaks.mixin.chat.ChatSessionAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.LocalChatSession;
import net.minecraft.network.chat.RemoteChatSession;
import org.jspecify.annotations.Nullable;

public final class ChatSafety {

    // Levels //
        public enum Level {
            SECURE,
            SINGLEPLAYER,
            UNINTRUSIVE,
            INSECURE,
            REALMS,
            UNKNOWN,
            UNDEFINED;

            public boolean secure() {
                return this == SECURE || this == SINGLEPLAYER;
            }

            public String key() {
                return name().toLowerCase(Locale.ROOT);
            }
        }
    // END Levels //

    private static final int ACKNOWLEDGE_TICKS = 60;
    private static final List<Runnable> ACTIONS = new ArrayList<>();
    private static Level level = Level.UNDEFINED;
    private static boolean allowed;
    private static boolean reportsOff;
    private static boolean hidePrompt;
    private static @Nullable String address;
    private static @Nullable String lastMessage;
    private static @Nullable ClientPacketListener owner;
    private static int ticksLeft;

    private ChatSafety() {
    }

    // Lifecycle //
        public static void register() {
            ClientPlayConnectionEvents.INIT.register(
                (handler, client) -> reset(client.getCurrentServer())
            );

            ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> client.execute(() -> join(
                    client,
                    handler
                ))
            );

            ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> client.execute(() -> reset(null))
            );

            ClientTickEvents.END_CLIENT_TICK.register(ChatSafety::tick);
        }

        private static void reset(@Nullable ServerData server) {
            level = Level.UNDEFINED;
            allowed = false;
            reportsOff = false;
            hidePrompt = false;
            lastMessage = null;
            address = server == null
                ? null
                : server.ip.toLowerCase(Locale.ROOT);
            if (server != null && server.isRealm()) {
                level = Level.REALMS;
                allowed = true;
            }
            ACTIONS.clear();
            owner = null;
        }

        private static void join(
            Minecraft client,
            ClientPacketListener connection
        ) {
            if (client.isLocalServer()) {
                level = Level.SINGLEPLAYER;
            } else if (level == Level.REALMS) {
                allow();
            } else if (reportsOff || !connection.onlineMode()) {
                level = Level.SECURE;
            } else if (mode() == ChatConfig.SigningMode.ALWAYS
                    || SecureChat.enforced() && mode() != ChatConfig.SigningMode.NEVER) {
                level = Level.INSECURE;
                allow();
            } else {
                level = Level.UNKNOWN;
            }
        }
    // END Lifecycle //

    // State //
        public static Level level() {
            return level;
        }

        public static boolean allowed() {
            return allowed;
        }

        public static boolean signs() {
            return mode() != ChatConfig.SigningMode.NEVER && (allowed || SecureChat.enforced());
        }

        public static ChatConfig.SigningMode chosenMode() {
            ChatConfig.Safety config = ChatConfig.get().safety;
            return address == null
                ? ChatConfig.SigningMode.DEFAULT
                : config.servers.getOrDefault(
                    address,
                    ChatConfig.SigningMode.DEFAULT
                );
        }

        public static ChatConfig.SigningMode mode() {
            ChatConfig.SigningMode chosen = chosenMode();
            return chosen == ChatConfig.SigningMode.DEFAULT
                ? ChatConfig.get().safety.signingMode
                : chosen;
        }

        public static void choose(ChatConfig.SigningMode chosen) {
            if (address == null) {
                return;
            }
            if (chosen == ChatConfig.SigningMode.DEFAULT) {
                ChatConfig.get().safety.servers.remove(address);
            } else {
                ChatConfig.get().safety.servers.put(
                    address,
                    chosen
                );
            }
            ChatConfig.save();
        }

        public static void allow() {
            allowed = true;
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && signs()) {
                ClientPacketListener connection = client.player.connection;
                if (((ChatSessionAccessor) connection).mmsTweaks$chatSession() == null) {
                    connection.prepareKeyPair();
                }
            }
        }

        public static void reportsOff() {
            reportsOff = true;
            if (level != Level.SINGLEPLAYER && level != Level.REALMS && level != Level.UNDEFINED) {
                level = Level.SECURE;
            }
        }

        public static void hidePrompt() {
            hidePrompt = true;
        }
    // END State //

    // Events //
        public static void sending() {
            boolean undetermined = level == Level.UNKNOWN || level == Level.UNDEFINED;
            if (undetermined && !signs()) {
                level = Level.UNINTRUSIVE;
            }
        }

        public static void signedReceived() {
            if (level == Level.SECURE) {
                level = Level.UNINTRUSIVE;
            }
        }

        public static void typed(String message) {
            lastMessage = message;
        }

        public static @Nullable Component signingRequested() {
            Component replacement = Component.translatable("mms_tweaks.chat.signing.requested");
            if (level != Level.REALMS) {
                level = Level.INSECURE;
            }
            if (signs()) {
                return replacement;
            }
            boolean hide = ChatConfig.get().safety.hideSigningRequestMessage;
            ChatConfig.SigningMode mode = mode();
            if (mode == ChatConfig.SigningMode.ON_DEMAND) {
                if (lastMessage != null) {
                    resendLater(lastMessage);
                }
                allow();
                return hide
                    ? null
                    : replacement;
            }
            if (mode == ChatConfig.SigningMode.PROMPT && !hidePrompt) {
                Minecraft client = Minecraft.getInstance();
                client.gui.setScreen(new SigningPromptScreen(
                    client.gui.screen() instanceof ChatScreen chat
                        ? chat
                        : new ChatScreen(
                            "",
                            false
                        )
                ));
                return hide
                    ? null
                    : replacement;
            }
            return replacement;
        }

        public static boolean holdForSigning(String message) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (mode() != ChatConfig.SigningMode.ALWAYS
                    || signs()
                    || connection == null
                    || !connection.onlineMode()) {
                return false;
            }
            level = Level.INSECURE;
            resendLater(message);
            allow();
            return true;
        }
    // END Events //

    // Resending //
        private static void resendLater(String message) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != owner) {
                ACTIONS.clear();
                owner = connection;
            }
            ACTIONS.add(() -> resend(message));
            ticksLeft = ACKNOWLEDGE_TICKS;
        }

        private static void resend(String message) {
            Minecraft client = Minecraft.getInstance();
            ChatScreen screen = client.gui.screen() instanceof ChatScreen chat
                ? chat
                : new ChatScreen(
                    "",
                    false
                );
            screen.handleChatInput(
                message,
                false
            );
        }

        private static void tick(Minecraft client) {
            if (ACTIONS.isEmpty()) {
                return;
            }
            ClientPacketListener connection = client.getConnection();
            if (connection == null || connection != owner) {
                ACTIONS.clear();
                owner = null;
                return;
            }
            LocalChatSession session = ((ChatSessionAccessor) connection).mmsTweaks$chatSession();
            if (session == null || !acknowledged(
                connection,
                session
            ) && --ticksLeft > 0) {
                return;
            }
            List<Runnable> due = new ArrayList<>(ACTIONS);

            ACTIONS.clear();
            owner = null;

            due.forEach(Runnable::run);
        }

        private static boolean acknowledged(
            ClientPacketListener connection,
            LocalChatSession session
        ) {
            PlayerInfo info = connection.getPlayerInfo(connection.getLocalGameProfile().id());
            RemoteChatSession remote = info == null
                ? null
                : info.getChatSession();
            return remote != null && remote.sessionId().equals(session.sessionId());
        }
    // END Resending //
}
