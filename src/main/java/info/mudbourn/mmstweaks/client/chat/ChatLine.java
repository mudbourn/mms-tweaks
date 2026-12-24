package info.mudbourn.mmstweaks.client.chat;

import com.google.gson.JsonElement;
import java.util.List;
import net.minecraft.network.chat.Component;

public record ChatLine(
    Component plain,
    int count,
    JsonElement encoded
) {

    private static final int MAX_DIGITS = 9;

    public Component timestamp() {
        return part(0);
    }

    public Component content() {
        List<Component> siblings = plain.getSiblings();
        return siblings.size() > 1
            ? siblings.get(1)
            : plain;
    }

    public static int count(Component plain) {
        List<Component> siblings = plain.getSiblings();
        if (siblings.size() < 3) {
            return 1;
        }
        String digits = siblings.get(2)
            .getString()
            .replaceAll(
                "\\u00a7[0-9a-fk-or]|\\D",
                ""
            );
        return digits.isEmpty() || digits.length() > MAX_DIGITS
            ? 1
            : Integer.parseInt(digits);
    }

    private Component part(int index) {
        List<Component> siblings = plain.getSiblings();
        return siblings.size() > index
            ? siblings.get(index)
            : Component.empty();
    }
}
