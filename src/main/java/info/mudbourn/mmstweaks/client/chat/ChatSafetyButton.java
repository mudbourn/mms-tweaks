package info.mudbourn.mmstweaks.client.chat;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public final class ChatSafetyButton extends AbstractButton {

    private static final int SIZE = 20;
    private static final int ICON_SIZE = 12;
    private static final int RIGHT = 23;
    private static final int RISE = 37;

    private String shown = "";

    public ChatSafetyButton(
        int screenWidth,
        int screenHeight
    ) {
        super(
            screenWidth - RIGHT,
            screenHeight - RISE,
            SIZE,
            SIZE,
            Component.translatable("mms_tweaks.chat.safety.button")
        );
    }

    @Override
    public void onPress(InputWithModifiers input) {
        ChatConfig.SigningMode[] modes = ChatConfig.SigningMode.values();
        ChatSafety.choose(modes[(ChatSafety.chosenMode().ordinal() + 1) % modes.length]);
    }

    @Override
    protected void extractContents(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick
    ) {
        refreshTooltip();

        extractDefaultSprite(graphics);

        ChatSafety.Level level = ChatSafety.level() == ChatSafety.Level.SINGLEPLAYER
            ? ChatSafety.Level.SECURE
            : ChatSafety.level();
        graphics.blitSprite(
            RenderPipelines.GUI_TEXTURED,
            Identifier.fromNamespaceAndPath(
                "mms_tweaks",
                "chat/safety_" + level.key()
            ),
            getX() + (SIZE - ICON_SIZE) / 2,
            getY() + (SIZE - ICON_SIZE) / 2,
            ICON_SIZE,
            ICON_SIZE
        );
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    private void refreshTooltip() {
        String state = ChatSafety.level().key() + ChatSafety.allowed() + ChatSafety.chosenMode();
        if (!state.equals(shown)) {
            shown = state;
            setTooltip(Tooltip.create(tooltip()));
        }
    }

    private static Component tooltip() {
        ChatSafety.Level level = ChatSafety.level();
        boolean realms = level == ChatSafety.Level.REALMS;
        boolean signing = ChatSafety.allowed() && ChatSafety.signs();
        MutableComponent tooltip = Component.translatable("mms_tweaks.chat.safety.level." + level.key());
        if (signing && !realms) {
            tooltip = Component.translatable("mms_tweaks.chat.safety.level.insecure_signing");
        } else if (level == ChatSafety.Level.SINGLEPLAYER) {
            return tooltip;
        }
        tooltip.append(CommonComponents.NEW_LINE)
            .append(CommonComponents.NEW_LINE)
            .append(Component.translatable("mms_tweaks.chat.safety.signing." + status(signing)));
        if (realms) {
            return tooltip;
        }
        ChatConfig.SigningMode chosen = ChatSafety.chosenMode();
        return tooltip.append(CommonComponents.NEW_LINE)
            .append(CommonComponents.NEW_LINE)
            .append(Component.translatable("mms_tweaks.chat.safety.controls"))
            .append(CommonComponents.NEW_LINE)
            .append(CommonComponents.NEW_LINE)
            .append(Component.translatable(
                "mms_tweaks.chat.safety.mode",
                name(chosen).withStyle(
                    ChatFormatting.BOLD,
                    ChatFormatting.AQUA
                )
            ))
            .append(CommonComponents.NEW_LINE)
            .append(Component.translatable("mms_tweaks.chat.safety.mode." + key(ChatSafety.mode()) + ".tooltip"));
    }

    private static String status(boolean signing) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null && !connection.onlineMode()) {
            return "disabled_offline";
        }
        if (ChatSafety.level() == ChatSafety.Level.REALMS) {
            return "allowed_realms";
        }
        if (ChatSafety.mode() == ChatConfig.SigningMode.ALWAYS) {
            return signing
                ? "allowed"
                : "disabled_allowance_pending";
        }
        return signing
            ? "allowed_session"
            : "disabled";
    }

    private static MutableComponent name(ChatConfig.SigningMode mode) {
        String key = "mms_tweaks.chat.safety.mode." + key(mode);
        return mode == ChatConfig.SigningMode.DEFAULT
            ? Component.translatable(
                key,
                name(ChatConfig.get().safety.signingMode)
            )
            : Component.translatable(key);
    }

    private static String key(ChatConfig.SigningMode mode) {
        return mode.name().toLowerCase(Locale.ROOT);
    }
}
