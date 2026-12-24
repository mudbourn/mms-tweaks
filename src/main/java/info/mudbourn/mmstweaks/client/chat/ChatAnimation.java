package info.mudbourn.mmstweaks.client.chat;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.util.Util;

public final class ChatAnimation {

    private static final float INPUT_DISTANCE = 8.0F;
    private static final float BACK = 1.70158F;
    private static final Map<GuiMessage, Long> ARRIVALS = new IdentityHashMap<>();

    private static long since;

    private ChatAnimation() {
    }

    public static void arrived(GuiMessage message) {
        since = Util.getMillis();
        ARRIVALS.values().removeIf(arrival -> since - arrival > ChatConfig.get().animation.messageMillis);
        ARRIVALS.put(
            message,
            since
        );
    }

    public static float slide(int scroll) {
        ChatConfig.Animation config = ChatConfig.get().animation;
        if (scroll != 0 || !config.messages) {
            return 0.0F;
        }
        Minecraft client = Minecraft.getInstance();
        int lineHeight = (int) (9.0 * (client.options.chatLineSpacing().get() + 1.0));
        double scale = client.options.chatScale().get();
        return (float) (lineHeight * 0.8 * (1.0F - progress(since)) * scale);
    }

    public static float opacity(GuiMessage.Line line) {
        ChatConfig.Animation config = ChatConfig.get().animation;
        Long arrival = ARRIVALS.get(line.parent());
        if (!config.messages || !config.opacity || arrival == null) {
            return 1.0F;
        }
        return (float) (0.5 - Math.cos(progress(arrival) * Math.PI) / 2.0);
    }

    public static float input(long opened) {
        ChatConfig.Animation config = ChatConfig.get().animation;
        Minecraft client = Minecraft.getInstance();
        if (!config.textField || client.player != null && client.player.isSleeping()) {
            return 0.0F;
        }
        float left = 1.0F - fraction(
            opened,
            config.textFieldMillis
        );
        float eased = (BACK + 1.0F) * left * left * left - BACK * left * left;
        return INPUT_DISTANCE * eased * client.getWindow().getHeight() / 1080.0F;
    }

    private static float progress(long start) {
        return fraction(
            start,
            ChatConfig.get().animation.messageMillis
        );
    }

    private static float fraction(
        long start,
        int duration
    ) {
        return duration <= 0
            ? 1.0F
            : Math.min(
                (float) (Util.getMillis() - start) / duration,
                1.0F
            );
    }
}
