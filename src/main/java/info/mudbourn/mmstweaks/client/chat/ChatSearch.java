package info.mudbourn.mmstweaks.client.chat;

import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.jspecify.annotations.Nullable;

public final class ChatSearch {

    private static final int TYPING_DELAY = 3;

    private static boolean shown = true;
    private static boolean active;
    private static String query = "";
    private static String error = "";
    private static Status status = Status.IDLE;
    private static @Nullable Predicate<String> filter;
    private static int delay;

    public enum Status {
        IDLE,
        MATCHED,
        NOTHING,
        INVALID
    }

    private ChatSearch() {
    }

    public static boolean shown() {
        return shown;
    }

    public static void shown(boolean value) {
        shown = value;
    }

    public static String query() {
        return query;
    }

    public static Status status() {
        return status;
    }

    public static String error() {
        return error;
    }

    public static void start() {
        if (!ChatConfig.get().search.drafting) {
            query = "";
        }
        active = shown;
        apply();
    }

    public static void end() {
        active = false;
        apply();
    }

    public static void query(String value) {
        if (value.equals(query)) {
            return;
        }
        query = value;
        delay = TYPING_DELAY;
    }

    public static void tick() {
        if (delay > 0 && --delay == 0) {
            apply();
        }
    }

    public static boolean matches(GuiMessage message) {
        return filter == null || filter.test(text(message));
    }

    public static void apply() {
        delay = 0;
        Predicate<String> previous = filter;
        filter = null;
        status = Status.IDLE;
        error = "";
        if (active && !query.isEmpty()) {
            compile();
        }
        if (previous != null || filter != null) {
            Minecraft.getInstance().gui.hud.getChat().rescaleChat();
        }
    }

    private static void compile() {
        ChatConfig.Search config = ChatConfig.get().search;
        Predicate<String> next;
        if (config.regex) {
            try {
                Pattern pattern = Pattern.compile(
                    query,
                    config.caseSensitive
                        ? 0
                        : Pattern.CASE_INSENSITIVE
                );
                next = text -> pattern.matcher(text).matches();
            } catch (PatternSyntaxException e) {
                status = Status.INVALID;
                error = e.getMessage()
                    .lines()
                    .findFirst()
                    .orElse("");
                return;
            }
        } else {
            String wanted = query;
            next = config.caseSensitive
                ? text -> text.contains(wanted)
                : text -> containsIgnoreCase(
                    text,
                    wanted
                );
        }
        boolean found = ChatPipeline.chat()
            .mmsTweaks$all()
            .stream()
            .anyMatch(message -> next.test(text(message)));
        status = found
            ? Status.MATCHED
            : Status.NOTHING;
        filter = !found && config.emptyShowsFull
            ? null
            : next;
    }

    private static boolean containsIgnoreCase(
        String text,
        String wanted
    ) {
        for (int i = 0; i <= text.length() - wanted.length(); i++) {
            if (text.regionMatches(
                true,
                i,
                wanted,
                0,
                wanted.length()
            )) {
                return true;
            }
        }
        return false;
    }

    private static String text(GuiMessage message) {
        ChatLine line = ChatLineHolder.of(message);
        return ChatFormatting.stripFormatting(ChatHeads.without(line == null
            ? message.content()
            : line.plain()).getString());
    }
}
