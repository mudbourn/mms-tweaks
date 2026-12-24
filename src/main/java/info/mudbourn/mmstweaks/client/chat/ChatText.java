package info.mudbourn.mmstweaks.client.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

public final class ChatText {

    private static final char SECTION = '\u00a7';
    private static final Pattern CODE = Pattern.compile("(?<!\\\\)&([0-9a-fk-or])");
    private static final Pattern ESCAPED = Pattern.compile("\\\\(&[0-9a-fk-or])");

    private ChatText() {
    }

    public static String codes(String format) {
        String coded = CODE.matcher(format).replaceAll(SECTION + "$1");
        return ESCAPED.matcher(coded)
            .replaceAll("$1")
            .replace(
                "\\n",
                "\n"
            );
    }

    public static MutableComponent fill(
        String format,
        String value,
        int color
    ) {
        return Component.literal(codes(format).replace(
            "$",
            value
        )).withColor(color);
    }

    public static String formatted(
        Component component,
        UnaryOperator<String> marker
    ) {
        StringBuilder out = new StringBuilder();
        Style[] last = {
            Style.EMPTY
        };
        component.visit(
            (style, text) -> {
                if (text.isBlank()) {
                    out.append(text);
                    return Optional.empty();
                }
                int start = 0;
                while (start < text.length() && Character.isWhitespace(text.charAt(start))) {
                    start++;
                }
                out.append(
                    text,
                    0,
                    start
                );
                for (String code : changes(
                    last[0],
                    style
                )) {
                    out.append(marker.apply(code));
                }
                out.append(text.substring(start).replace(
                    SECTION,
                    '&'
                ));
                last[0] = style;
                return Optional.empty();
            },
            Style.EMPTY
        );
        return out.toString();
    }

    private static List<String> changes(
        Style from,
        Style to
    ) {
        List<String> codes = new ArrayList<>();
        if (from.equals(to)) {
            return codes;
        }
        boolean reset = from.isBold() && !to.isBold()
            || from.isItalic() && !to.isItalic()
            || from.isUnderlined() && !to.isUnderlined()
            || from.isStrikethrough() && !to.isStrikethrough()
            || from.isObfuscated() && !to.isObfuscated()
            || from.getColor() != null && to.getColor() == null;
        if (reset) {
            codes.add("&r");
        }
        Style base = reset
            ? Style.EMPTY
            : from;
        if (to.getColor() != null && !Objects.equals(
            base.getColor(),
            to.getColor()
        )) {
            codes.add(colorCode(to.getColor()));
        }
        if (to.isBold() && !base.isBold()) {
            codes.add("&l");
        }
        if (to.isItalic() && !base.isItalic()) {
            codes.add("&o");
        }
        if (to.isUnderlined() && !base.isUnderlined()) {
            codes.add("&n");
        }
        if (to.isStrikethrough() && !base.isStrikethrough()) {
            codes.add("&m");
        }
        if (to.isObfuscated() && !base.isObfuscated()) {
            codes.add("&k");
        }
        return codes;
    }

    private static String colorCode(TextColor color) {
        for (ChatFormatting formatting : ChatFormatting.values()) {
            TextColor named = TextColor.fromLegacyFormat(formatting);
            if (named != null && named.getValue() == color.getValue()) {
                return "&" + formatting.toString().charAt(1);
            }
        }
        return "&" + color.serialize();
    }
}
