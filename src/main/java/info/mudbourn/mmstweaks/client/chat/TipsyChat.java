package info.mudbourn.mmstweaks.client.chat;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.effect.MobEffectInstance;
import umpaz.brewinandchewin.client.utility.BnCClientTextUtils;
import umpaz.brewinandchewin.common.BnCConfiguration;
import umpaz.brewinandchewin.common.registry.BnCEffects;

public final class TipsyChat {

    private static final Map<String, Integer> CONTENT_INDEX = Map.of(
        "chat.type.text",
        1,
        "chat.type.emote",
        1,
        "chat.type.announcement",
        1,
        "chat.type.team.text",
        2,
        "chat.type.team.sent",
        2,
        "commands.message.display.incoming",
        1,
        "commands.message.display.outgoing",
        1
    );

    private TipsyChat() {
    }

    public static Component scramble(Component message) {
        if (!(message.getContents() instanceof TranslatableContents chat)) {
            return message;
        }

        Integer index = CONTENT_INDEX.get(chat.getKey());
        LocalPlayer reader = Minecraft.getInstance().player;
        if (index == null || reader == null || chat.getArgs().length <= index) {
            return message;
        }

        int senderLevel = BnCClientTextUtils.tipsyMessageLevel;
        long seed = BnCClientTextUtils.generatedRandom
            ? BnCClientTextUtils.randomSeed
            : reader.getRandom().nextLong();
        try {
            return scrambles(
                reader,
                senderLevel
            )
                ? withContent(
                    message,
                    chat,
                    index,
                    seed
                )
                : message;
        } finally {
            BnCClientTextUtils.tipsyMessageLevel = 0;
            BnCClientTextUtils.randomSeed = 0L;
            BnCClientTextUtils.generatedRandom = false;
        }
    }

    private static boolean scrambles(
        LocalPlayer reader,
        int senderLevel
    ) {
        if (!BnCConfiguration.CLIENT_CONFIG.get().scrambleChat()) {
            return false;
        }

        int threshold = BnCConfiguration.COMMON_CONFIG.get().root().levelChatScramble();
        MobEffectInstance tipsy = reader.getEffect(BnCEffects.TIPSY);
        int readerLevel = tipsy == null
            ? -1
            : tipsy.getAmplifier();
        return senderLevel > 0 && senderLevel >= threshold || readerLevel >= threshold;
    }

    private static Component withContent(
        Component message,
        TranslatableContents chat,
        int index,
        long seed
    ) {
        Object[] args = chat.getArgs().clone();
        Component content = args[index] instanceof Component component
            ? component
            : Component.literal(String.valueOf(args[index]));
        args[index] = BnCClientTextUtils.modifyComponents(
            content,
            seed
        );

        MutableComponent scrambled = Component.translatableWithFallback(
            chat.getKey(),
            chat.getFallback(),
            args
        ).withStyle(message.getStyle());
        message.getSiblings().forEach(scrambled::append);
        return scrambled;
    }
}
