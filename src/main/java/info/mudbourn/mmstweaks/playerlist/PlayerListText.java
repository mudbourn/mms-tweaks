package info.mudbourn.mmstweaks.playerlist;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

final class PlayerListText {

    private static final Pattern TOKEN = Pattern.compile("&#([0-9a-fA-F]{6})|&([0-9a-fk-orA-FK-OR])|\\{([a-z]+)}|\n");
    private static final int TITLE_FROM = 0x4ADEFF;
    private static final int TITLE_TO = 0x3D8EFF;
    private static final int PING = 0xFFBA26;
    private static final int RAINBOW_STEPS = 10;

    private final MinecraftServer server;
    private final ServerPlayer player;
    private final int step;

    PlayerListText(
        MinecraftServer server,
        ServerPlayer player,
        int step
    ) {
        this.server = server;
        this.player = player;
        this.step = step;
    }

    Component parse(String text) {
        MutableComponent parsed = Component.empty();
        Matcher matcher = TOKEN.matcher(text);
        Style style = Style.EMPTY;
        int end = 0;
        while (matcher.find()) {
            append(
                parsed,
                text.substring(
                    end,
                    matcher.start()
                ),
                style
            );
            end = matcher.end();

            if (matcher.group(1) != null) {
                style = Style.EMPTY.withColor(Integer.parseInt(
                    matcher.group(1),
                    16
                ));
            } else if (matcher.group(2) != null) {
                style = style.applyLegacyFormat(ChatFormatting.getByCode(matcher.group(2).charAt(0)));
            } else if (matcher.group(3) == null) {
                parsed.append("\n");
                style = Style.EMPTY;
            } else {
                Component value = value(matcher.group(3));
                parsed.append(Component.empty()
                    .withStyle(style)
                    .append(value == null
                        ? Component.literal(matcher.group())
                        : value));
            }
        }

        append(
            parsed,
            text.substring(end),
            style
        );
        return parsed;
    }

    private static void append(
        MutableComponent parsed,
        String text,
        Style style
    ) {
        if (!text.isEmpty()) {
            parsed.append(Component.literal(text).withStyle(style));
        }
    }

    private @Nullable Component value(String token) {
        return switch (token) {
            case "title" -> gradient();
            case "rainbow" -> rainbow();
            case "online" -> Component.literal(String.valueOf(server.getPlayerList().getPlayerCount()));
            case "max" -> Component.literal(String.valueOf(server.getPlayerList().getMaxPlayers()));
            case "tps" -> labeled(
                "tps",
                "TPS: %s",
                tps()
            );
            case "ping" -> labeled(
                "ping",
                "Ping: %s",
                Component.literal(String.valueOf(player.connection.latency())).withColor(PING)
            );
            case "health" -> labeled(
                "health",
                "Health: %s",
                yellow(String.valueOf(Mth.ceil(player.getHealth())))
            );
            case "playtime" -> labeled(
                "playtime",
                "Playtime: %s",
                yellow(playtime())
            );
            case "time" -> labeled(
                "time",
                "Time: %s",
                yellow(time())
            );
            case "world" -> labeled(
                "world",
                "World: %s",
                yellow(world())
            );
            default -> null;
        };
    }

    private static Component labeled(
        String key,
        String fallback,
        Component value
    ) {
        return Component.translatableWithFallback(
            "mms_tweaks.playerlist." + key,
            fallback,
            value
        ).withStyle(ChatFormatting.GRAY);
    }

    private static Component yellow(String text) {
        return Component.literal(text).withStyle(ChatFormatting.YELLOW);
    }

    private static Component gradient() {
        int last = Math.max(
            titlePoints().length - 1,
            1
        );
        return title(i -> ARGB.srgbLerp(
            (float) i / last,
            TITLE_FROM,
            TITLE_TO
        ));
    }

    private Component rainbow() {
        int length = Math.max(
            titlePoints().length,
            1
        );
        float offset = (float) (step % RAINBOW_STEPS) / RAINBOW_STEPS;
        return title(i -> Mth.hsvToRgb(
            Mth.frac((float) i / length + offset),
            1.0F,
            1.0F
        ));
    }

    private static Component title(IntUnaryOperator color) {
        int[] points = titlePoints();
        MutableComponent title = Component.empty();
        for (int i = 0; i < points.length; i++) {
            title.append(Component.literal(Character.toString(points[i])).withColor(color.applyAsInt(i)));
        }
        return title.withStyle(ChatFormatting.BOLD);
    }

    private static int[] titlePoints() {
        return PlayerListConfig.get().title.codePoints().toArray();
    }

    private Component tps() {
        double nanos = Math.max(
            server.getAverageTickTimeNanos(),
            1L
        );
        double tps = Math.min(
            server.tickRateManager().tickrate(),
            1.0E9 / nanos
        );
        ChatFormatting color = tps > 19.0 ? ChatFormatting.GREEN : tps > 16.0 ? ChatFormatting.GOLD : ChatFormatting.RED;
        return Component.literal(String.format(
            Locale.ROOT,
            "%.1f",
            tps
        )).withStyle(color);
    }

    private String playtime() {
        int minutes = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 1200;
        return String.format(
            Locale.ROOT,
            "%dh %dm",
            minutes / 60,
            minutes % 60
        );
    }

    private String time() {
        long ticks = Math.floorMod(
            player.level().getDefaultClockTime() + 6000L,
            24000L
        );
        return String.format(
            Locale.ROOT,
            "%02d:%02d",
            ticks / 1000L,
            ticks % 1000L * 60L / 1000L
        );
    }

    private String world() {
        return Arrays.stream(player.level().dimension().identifier().getPath().split("[_/]"))
            .filter(word -> !word.isEmpty())
            .map(word -> word.substring(
                0,
                1
            ).toUpperCase(Locale.ROOT) + word.substring(1))
            .collect(Collectors.joining(" "));
    }
}
