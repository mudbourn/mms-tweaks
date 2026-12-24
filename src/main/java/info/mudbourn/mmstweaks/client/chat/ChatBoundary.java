package info.mudbourn.mmstweaks.client.chat;

import info.mudbourn.mmstweaks.mixin.chat.ChatComponentAccessor;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class ChatBoundary {

    private static final String MARK = "mms_tweaks:boundary";

    private static @Nullable GuiMessage waiting;

    private ChatBoundary() {
    }

    public static void add() {
        Minecraft client = Minecraft.getInstance();
        ChatConfig config = ChatConfig.get();
        if (!config.boundary.enabled || config.log.vanillaClearing || client.level == null) {
            return;
        }
        List<GuiMessage> all = ChatPipeline.chat().mmsTweaks$all();
        if (!all.isEmpty() && isBoundary(all.getFirst())) {
            ChatPipeline.remove(all.getFirst());
        }
        Component plain = Component.empty()
            .append(Component.empty())
            .append(ChatText.fill(
                config.boundary.format,
                name(client),
                ChatConfig.color(
                    config.boundary.color,
                    0x55FFFF
                )
            ).withStyle(style -> style.withInsertion(MARK)))
            .append(Component.empty());
        waiting = ChatLineHolder.attach(
            new GuiMessage(
                client.gui.hud.getGuiTicks(),
                plain,
                null,
                GuiMessageSource.SYSTEM_CLIENT,
                null
            ),
            new ChatLine(
                plain,
                1,
                ChatLog.encode(plain)
            )
        );
        ChatComponentAccessor chat = ChatPipeline.chat();
        chat.mmsTweaks$display(waiting);
        chat.mmsTweaks$queue(waiting);
    }

    public static void tick(Minecraft client) {
        if (waiting == null || client.level == null || client.gui.screen() != null) {
            return;
        }
        GuiMessage stamped = new GuiMessage(
            client.gui.hud.getGuiTicks(),
            waiting.content(),
            null,
            waiting.source(),
            null
        );
        ChatLine line = ChatLineHolder.of(waiting);
        if (line != null) {
            ChatLineHolder.attach(
                stamped,
                line
            );
        }
        ChatComponentAccessor chat = ChatPipeline.chat();
        chat.mmsTweaks$all().replaceAll(message -> message == waiting
            ? stamped
            : message);
        List<GuiMessage.Line> lines = chat.mmsTweaks$trimmed();
        lines.replaceAll(other -> other.parent() == waiting
            ? new GuiMessage.Line(
                stamped,
                other.content(),
                other.endOfEntry()
            )
            : other);
        waiting = null;
    }

    private static boolean isBoundary(GuiMessage message) {
        ChatLine line = ChatLineHolder.of(message);
        return line != null && MARK.equals(line.content().getStyle().getInsertion());
    }

    private static String name(Minecraft client) {
        if (client.getSingleplayerServer() != null) {
            return client.getSingleplayerServer().getWorldData().getLevelName();
        }
        ServerData server = client.getCurrentServer();
        return server == null
            ? Component.translatable("mms_tweaks.chat.unknown_server").getString()
            : server.name;
    }
}
