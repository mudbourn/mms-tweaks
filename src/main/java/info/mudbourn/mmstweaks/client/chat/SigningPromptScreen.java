package info.mudbourn.mmstweaks.client.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.WarningScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class SigningPromptScreen extends WarningScreen {

    private static final Component TITLE = Component.translatable("mms_tweaks.chat.signing.title")
        .withStyle(ChatFormatting.BOLD);
    private static final Component CONTENTS = Component.translatable("mms_tweaks.chat.signing.contents");

    private final Screen parent;

    public SigningPromptScreen(Screen parent) {
        super(
            TITLE,
            CONTENTS,
            Component.translatable("mms_tweaks.chat.signing.hide"),
            CommonComponents.joinForNarration(
                TITLE,
                CONTENTS
            )
        );
        this.parent = parent;
    }

    @Override
    protected Layout addFooterButtons() {
        LinearLayout buttons = LinearLayout.horizontal().spacing(8);
        buttons.addChild(Button.builder(
            Component.translatable("mms_tweaks.chat.signing.allow"),
            button -> {
                ChatSafety.allow();
                minecraft.gui.setScreen(parent);
            }
        ).build());

        buttons.addChild(Button.builder(
            Component.translatable("mms_tweaks.chat.signing.dismiss"),
            button -> {
                if (stopShowing != null && stopShowing.selected()) {
                    ChatSafety.hidePrompt();
                }
                onClose();
            }
        ).build());
        return buttons;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
