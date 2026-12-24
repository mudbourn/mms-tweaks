package info.mudbourn.mmstweaks.client.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.WarningScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class DeletionWarningScreen extends WarningScreen {

    private static final Component TITLE = Component.translatable("mms_tweaks.chat.delete.title")
        .withStyle(ChatFormatting.RED);

    private final Screen parent;
    private final int scroll;
    private final Runnable erase;

    public DeletionWarningScreen(
        Screen parent,
        Component chat,
        int scroll,
        Runnable erase
    ) {
        super(
            TITLE,
            chat,
            Component.translatable("multiplayerWarning.check"),
            CommonComponents.joinForNarration(
                TITLE,
                chat
            )
        );
        this.parent = parent;
        this.scroll = scroll;
        this.erase = erase;
    }

    @Override
    protected Layout addFooterButtons() {
        LinearLayout buttons = LinearLayout.horizontal().spacing(8);
        buttons.addChild(Button.builder(
            CommonComponents.GUI_PROCEED,
            button -> proceed()
        ).build());

        buttons.addChild(Button.builder(
            CommonComponents.GUI_CANCEL,
            button -> onClose()
        ).build());
        return buttons;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
        minecraft.gui.hud.getChat().scrollChat(scroll);
    }

    private void proceed() {
        if (stopShowing != null && stopShowing.selected()) {
            ChatConfig.get().menu.deletionWarning = false;
            ChatConfig.save();
        }
        erase.run();
        onClose();
    }
}
