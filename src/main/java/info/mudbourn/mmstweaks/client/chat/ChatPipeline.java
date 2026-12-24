package info.mudbourn.mmstweaks.client.chat;

import com.google.gson.JsonElement;
import info.mudbourn.mmstweaks.mixin.chat.ChatComponentAccessor;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public final class ChatPipeline {

    private static final int SMALLEST_LIMIT = 100;
    private static final Set<String> DIVIDERS = Set.of(
        "",
        "\n",
        "-----------------------------------------------------"
    );
    private static final List<GuiMessage> COLLAPSING = new ArrayList<>();

    private ChatPipeline() {
    }

    public static int limit() {
        return Math.max(
            ChatConfig.get().log.maxMessages,
            SMALLEST_LIMIT
        );
    }

    public static ChatComponentAccessor chat() {
        return (ChatComponentAccessor) Minecraft.getInstance().gui.hud.getChat();
    }

    public static GuiMessage decorate(GuiMessage message) {
        Component contents = message.content();
        int count = repeats(contents) + 1;
        MutableComponent plain = Component.empty()
            .append(timestamp(Instant.now()))
            .append(contents.copy())
            .append(counter(count));
        ChatLine line = new ChatLine(
            plain,
            count,
            ChatLog.encode(plain)
        );
        GuiMessage shown = new GuiMessage(
            message.addedTime(),
            ChatHeads.leading(plain),
            message.signature(),
            message.source(),
            ChatConfig.get().animation.removeIndicator
                ? null
                : message.tag()
        );
        return ChatLineHolder.attach(
            shown,
            line
        );
    }

    public static void collapse() {
        COLLAPSING.forEach(ChatPipeline::remove);
        COLLAPSING.clear();
    }

    public static void remove(GuiMessage message) {
        ChatComponentAccessor chat = chat();
        List<GuiMessage.Line> lines = chat.mmsTweaks$trimmed();
        int scroll = chat.mmsTweaks$scroll();
        int visibleBelow = Math.min(
            scroll,
            lines.size()
        );
        int below = 0;
        for (int i = 0; i < visibleBelow; i++) {
            if (lines.get(i).parent() == message) {
                below++;
            }
        }
        lines.removeIf(line -> line.parent() == message);
        chat.mmsTweaks$all().removeIf(other -> other == message);
        int highest = Math.max(
            lines.size() - Minecraft.getInstance().gui.hud.getChat().getLinesPerPage(),
            0
        );
        chat.mmsTweaks$scroll(Math.clamp(
            scroll - below,
            0,
            highest
        ));
        ChatLog.markDirty();
    }

    public static void append(
        Component plain,
        JsonElement encoded,
        int time
    ) {
        ChatLine line = new ChatLine(
            plain,
            ChatLine.count(plain),
            encoded
        );
        GuiMessage message = ChatLineHolder.attach(
            new GuiMessage(
                time,
                ChatHeads.leading(plain),
                null,
                GuiMessageSource.SYSTEM_CLIENT,
                null
            ),
            line
        );
        ChatComponentAccessor chat = chat();
        chat.mmsTweaks$all().addLast(message);
        if (!ChatSearch.matches(message)) {
            return;
        }
        List<GuiMessage.Line> trimmed = chat.mmsTweaks$trimmed();
        if (trimmed.size() >= limit()) {
            return;
        }
        List<FormattedCharSequence> split = message.splitLines(
            Minecraft.getInstance().font,
            width()
        );
        for (int i = split.size() - 1; i >= 0; i--) {
            trimmed.addLast(new GuiMessage.Line(
                message,
                split.get(i),
                i == split.size() - 1
            ));
        }
    }

    public static int pixelWidth() {
        int configured = ChatConfig.get().layout.width;
        return configured > 0
            ? configured
            : ChatComponent.getWidth(Minecraft.getInstance().options.chatWidth().get());
    }

    public static int width() {
        return Mth.floor(pixelWidth() / Minecraft.getInstance().options.chatScale().get());
    }

    private static int repeats(Component contents) {
        COLLAPSING.clear();
        ChatConfig.Counter config = ChatConfig.get().counter;
        List<GuiMessage> all = chat().mmsTweaks$all();
        String text = contents.getString();
        if (!config.enabled || all.isEmpty() || DIVIDERS.contains(text)) {
            return 0;
        }
        int repeats = 0;
        int distance = Math.min(
            distance(config),
            all.size()
        );
        for (int i = 0; i < distance; i++) {
            ChatLine previous = ChatLineHolder.of(all.get(i));
            if (previous == null || !same(
                previous.content(),
                contents,
                config.checkStyle
            )) {
                continue;
            }
            repeats += previous.count();
            COLLAPSING.add(all.get(i));
        }
        return repeats;
    }

    private static int distance(ChatConfig.Counter config) {
        if (!config.compactChat || config.compactDistance == 1) {
            return 1;
        }
        return config.compactDistance <= 0
            ? Minecraft.getInstance().gui.hud.getChat().getLinesPerPage()
            : config.compactDistance;
    }

    private static boolean same(
        Component first,
        Component second,
        boolean checkStyle
    ) {
        if (!first.getString().equalsIgnoreCase(second.getString())) {
            return false;
        }
        return !checkStyle || looks(first).equals(looks(second));
    }

    private static List<Object> looks(Component component) {
        List<Object> looks = new ArrayList<>();
        component.visit(
            (style, text) -> {
                looks.add(text.toLowerCase(Locale.ROOT));
                looks.add(style
                    .withClickEvent(null)
                    .withHoverEvent(null)
                    .withInsertion(null));
                return Optional.empty();
            },
            Style.EMPTY
        );
        return looks;
    }

    private static Component timestamp(Instant now) {
        ChatConfig.Time config = ChatConfig.get().time;
        if (!config.enabled) {
            return Component.empty();
        }
        ZonedDateTime moment = now.atZone(ZoneId.systemDefault());
        MutableComponent stamp = ChatText.fill(
            config.wrap,
            format(
                config.format,
                "HH:mm:ss",
                moment
            ),
            ChatConfig.color(
                config.color,
                0xFF55FF
            )
        ).append(" ");
        String date = format(
            config.hoverFormat,
            "MM/dd/yyyy",
            moment
        );
        Component hover = ChatText.fill(
            config.hoverWrap,
            date,
            ChatConfig.color(
                config.hoverColor,
                0xFFFFFF
            )
        );
        Style style = stamp.getStyle().withInsertion(Long.toString(now.toEpochMilli()));
        if (config.hover) {
            style = style
                .withHoverEvent(new HoverEvent.ShowText(hover))
                .withClickEvent(new ClickEvent.SuggestCommand(hover.getString()));
        }
        return stamp.setStyle(style);
    }

    public static String format(
        String pattern,
        String fallback,
        ZonedDateTime moment
    ) {
        try {
            return DateTimeFormatter.ofPattern(pattern).format(moment);
        } catch (IllegalArgumentException | DateTimeException e) {
            return DateTimeFormatter.ofPattern(fallback).format(moment);
        }
    }

    private static Component counter(int count) {
        if (count < 2) {
            return Component.empty();
        }
        ChatConfig.Counter config = ChatConfig.get().counter;
        return Component.literal(" ").append(ChatText.fill(
            config.format,
            Integer.toString(count),
            ChatConfig.color(
                config.color,
                0xFFFF55
            )
        ));
    }
}
