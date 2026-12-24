package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import info.mudbourn.mmstweaks.client.chat.ChatAnimation;
import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import info.mudbourn.mmstweaks.client.chat.ChatMenu;
import info.mudbourn.mmstweaks.client.chat.ChatSafety;
import info.mudbourn.mmstweaks.client.chat.ChatSafetyButton;
import info.mudbourn.mmstweaks.client.chat.ChatSearchBar;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {

    @Unique
    private static String mmsTweaks$draft = "";

    @Shadow
    protected EditBox input;

    @Shadow
    protected String initial;

    @Shadow
    private int historyPos;

    @Shadow
    @Final
    private boolean closeOnSubmit;

    @Unique
    private @Nullable ChatSearchBar mmsTweaks$search;

    @Unique
    private ChatMenu mmsTweaks$menu;

    @Unique
    private @Nullable ChatSafetyButton mmsTweaks$safety;

    @Unique
    private long mmsTweaks$opened;

    private ChatScreenMixin(Component title) {
        super(title);
    }

    @Inject(
        method = "<init>(Ljava/lang/String;ZZ)V",
        at = @At("TAIL")
    )
    private void mmsTweaks$restoreDraft(
        String text,
        boolean isDraft,
        boolean submitCloses,
        CallbackInfo ci
    ) {
        if (text.equals("/")) {
            return;
        }
        boolean drafting = ChatConfig.get().log.messageDrafting;
        boolean saving = Minecraft.getInstance().options.saveChatDrafts().get();
        if ((drafting || saving) && !mmsTweaks$draft.isBlank()) {
            initial = mmsTweaks$draft;
        } else if (!drafting && !saving && isDraft && submitCloses) {
            initial = "";
        }
    }

    @Inject(
        method = "init",
        at = @At("TAIL")
    )
    private void mmsTweaks$addOverlay(CallbackInfo ci) {
        if (mmsTweaks$opened == 0L) {
            mmsTweaks$opened = Util.getMillis();
        }
        if (ChatConfig.get().search.enabled) {
            EditBox box = ChatSearchBar.createBox(
                font,
                width,
                height
            );
            addWidget(box);
            mmsTweaks$search = new ChatSearchBar(
                (ChatScreen) (Object) this,
                input,
                box
            );
        }
        mmsTweaks$safety = ChatConfig.get().safety.showServerSafety
            ? new ChatSafetyButton(
                width,
                height
            )
            : null;
        mmsTweaks$menu = new ChatMenu(
            (ChatScreen) (Object) this,
            text -> {
                input.setValue(text);
                setFocused(input);
            }
        );
    }

    @Inject(
        method = "removed",
        at = @At("TAIL")
    )
    private void mmsTweaks$leave(CallbackInfo ci) {
        mmsTweaks$opened = 0L;
        mmsTweaks$menu.close();
        if (mmsTweaks$search != null) {
            mmsTweaks$search.leave();
        }
        if (input.getValue().equals("/")) {
            mmsTweaks$draft = "";
            minecraft.gui.hud.getChat().discardDraft();
        } else {
            mmsTweaks$draft = input.getValue();
        }
    }

    @ModifyReturnValue(
        method = "shouldDiscardDraft",
        at = @At("RETURN")
    )
    private boolean mmsTweaks$keepDraft(boolean discard) {
        return !ChatConfig.get().log.messageDrafting && discard;
    }

    @ModifyReturnValue(
        method = "normalizeChatMessage",
        at = @At("RETURN")
    )
    private String mmsTweaks$noteTyped(String message) {
        ChatSafety.typed(message);
        return message;
    }

    @Inject(
        method = "handleChatInput",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$signFirst(
        String text,
        boolean addToRecent,
        CallbackInfo ci
    ) {
        String message = ((ChatScreen) (Object) this).normalizeChatMessage(text);
        if (message.isEmpty() || !ChatSafety.holdForSigning(message)) {
            return;
        }
        if (addToRecent) {
            minecraft.gui.hud.getChat().addRecentChat(message);
        }
        ci.cancel();
    }

    @Inject(
        method = "keyPressed",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$keys(
        KeyEvent event,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (mmsTweaks$menu.key(event)) {
            cir.setReturnValue(true);
            return;
        }
        if (mmsTweaks$search == null) {
            return;
        }
        if (event.shortcutKey() == 'f' && event.hasControlDownWithQuirk()) {
            mmsTweaks$search.toggle();
            cir.setReturnValue(true);
            return;
        }
        if (!mmsTweaks$search.typing()) {
            return;
        }
        if (event.isEscape()) {
            mmsTweaks$search.close();
        } else if (event.input() == InputConstants.KEY_PAGEUP || event.input() == InputConstants.KEY_PAGEDOWN) {
            return;
        } else if (!event.isConfirmation()) {
            getFocused().keyPressed(event);
        }
        cir.setReturnValue(true);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return mmsTweaks$menu.swallow(event.codepoint()) || super.charTyped(event);
    }

    @Inject(
        method = "keyPressed",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"
        )
    )
    private void mmsTweaks$clearEscaped(
        KeyEvent event,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (!ChatConfig.get().log.messageDrafting
                && minecraft.options.saveChatDrafts().get()
                && event.isEscape()) {
            input.setValue("");
        }
    }

    @Inject(
        method = "keyPressed",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
        )
    )
    private void mmsTweaks$clearSent(
        KeyEvent event,
        CallbackInfoReturnable<Boolean> cir
    ) {
        mmsTweaks$draft = "";
        input.setValue("");
    }

    @WrapOperation(
        method = "keyPressed",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/ChatScreen;moveInHistory(I)V"
        )
    )
    private void mmsTweaks$searchHistory(
        ChatScreen screen,
        int direction,
        Operation<Void> original
    ) {
        if (!ChatConfig.get().search.prefix) {
            original.call(
                screen,
                direction
            );
            return;
        }
        int cursor = input.getCursorPosition();
        String prefix = input.getValue().substring(
            0,
            cursor
        );
        List<String> history = minecraft.gui.hud.getChat().getRecentChat();
        int offset = 0;
        for (int i = historyPos + direction; i >= 0 && i < history.size(); i += direction) {
            if (history.get(i).startsWith(prefix)) {
                offset = i - historyPos;
                break;
            }
        }
        original.call(
            screen,
            offset
        );
        input.setCursorPosition(cursor);
        input.setHighlightPos(cursor);
    }

    @Inject(
        method = "mouseClicked",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$clickOverlay(
        MouseButtonEvent event,
        boolean doubleClick,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (mmsTweaks$menu.click(event)
                || mmsTweaks$search != null && mmsTweaks$search.click(event)
                || mmsTweaks$safety != null && mmsTweaks$safety.mouseClicked(
                    event,
                    doubleClick
                )) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
        method = "mouseClicked",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/input/MouseButtonEvent;button()I"
        ),
        cancellable = true
    )
    private void mmsTweaks$click(
        MouseButtonEvent event,
        boolean doubleClick,
        CallbackInfoReturnable<Boolean> cir
    ) {
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        boolean right = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
        if (mmsTweaks$search != null && (left || right) && mmsTweaks$search.clickIcon(
            event.x(),
            event.y(),
            right
        )) {
            cir.setReturnValue(true);
            return;
        }
        if (right && mmsTweaks$menu.open(
            event.x(),
            event.y()
        )) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/CommandSuggestions;extractRenderState("
                + "Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"
        )
    )
    private void mmsTweaks$drawSearch(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick,
        CallbackInfo ci
    ) {
        if (mmsTweaks$safety != null) {
            mmsTweaks$safety.extractRenderState(
                graphics,
                mouseX,
                mouseY,
                partialTick
            );
        }
        if (mmsTweaks$search != null) {
            mmsTweaks$search.extract(
                graphics,
                mouseX,
                mouseY,
                partialTick
            );
        }
    }

    @Inject(
        method = "extractRenderState",
        at = @At("TAIL")
    )
    private void mmsTweaks$drawMenu(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick,
        CallbackInfo ci
    ) {
        mmsTweaks$menu.extract(
            graphics,
            mouseX,
            mouseY
        );
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;extractRenderState("
                + "Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;III"
                + "Lnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V"
        )
    )
    private void mmsTweaks$coverChat(
        ChatComponent chat,
        GuiGraphicsExtractor graphics,
        Font chatFont,
        int ticks,
        int mouseX,
        int mouseY,
        ChatComponent.DisplayMode mode,
        boolean insertionClickMode,
        Operation<Void> original
    ) {
        boolean covered = mmsTweaks$menu.covers(
            mouseX,
            mouseY
        );
        original.call(
            chat,
            graphics,
            chatFont,
            ticks,
            covered
                ? -1
                : mouseX,
            covered
                ? -1
                : mouseY,
            mode,
            insertionClickMode
        );
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"
        )
    )
    private void mmsTweaks$slideBar(
        GuiGraphicsExtractor graphics,
        int x0,
        int y0,
        int x1,
        int y1,
        int color,
        Operation<Void> original
    ) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(
            0.0F,
            ChatAnimation.input(mmsTweaks$opened)
        );
        original.call(
            graphics,
            x0,
            y0,
            x1,
            y1,
            color
        );
        graphics.pose().popMatrix();
    }

    @Inject(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"
        )
    )
    private void mmsTweaks$startWidgetSlide(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick,
        CallbackInfo ci
    ) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(
            0.0F,
            ChatAnimation.input(mmsTweaks$opened)
        );
    }

    @Inject(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            shift = At.Shift.AFTER
        )
    )
    private void mmsTweaks$endWidgetSlide(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick,
        CallbackInfo ci
    ) {
        graphics.pose().popMatrix();
    }
}
