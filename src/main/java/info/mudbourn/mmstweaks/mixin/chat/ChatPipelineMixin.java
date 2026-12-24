package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import info.mudbourn.mmstweaks.client.chat.ChatAnimation;
import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import info.mudbourn.mmstweaks.client.chat.ChatHeads;
import info.mudbourn.mmstweaks.client.chat.ChatLine;
import info.mudbourn.mmstweaks.client.chat.ChatLineHolder;
import info.mudbourn.mmstweaks.client.chat.ChatLog;
import info.mudbourn.mmstweaks.client.chat.ChatPipeline;
import info.mudbourn.mmstweaks.client.chat.ChatSearch;
import info.mudbourn.mmstweaks.client.chat.ChatShift;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatPipelineMixin {

    private static final String MMS_TWEAKS$RENDER = "extractRenderState("
        + "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;II"
        + "Lnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V";

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private List<?> messageDeletionQueue;

    @Shadow
    private int chatScrollbarPos;

    @ModifyExpressionValue(
        method = "addMessage",
        at = @At(
            value = "NEW",
            args = "class=net/minecraft/client/multiplayer/chat/GuiMessage"
        )
    )
    private GuiMessage mmsTweaks$decorate(GuiMessage message) {
        return ChatPipeline.decorate(message);
    }

    @WrapOperation(
        method = "addMessage",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;logChatMessage(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"
        )
    )
    private void mmsTweaks$logRaw(
        ChatComponent chat,
        GuiMessage message,
        Operation<Void> original,
        @Local(argsOnly = true) Component contents,
        @Local(argsOnly = true) GuiMessageTag tag
    ) {
        original.call(
            chat,
            new GuiMessage(
                message.addedTime(),
                contents,
                message.signature(),
                message.source(),
                tag
            )
        );
    }

    @Inject(
        method = "addMessage",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"
        )
    )
    private void mmsTweaks$collapse(
        CallbackInfo ci,
        @Local GuiMessage message
    ) {
        ChatLine line = ChatLineHolder.of(message);
        if (line != null && line.count() > 1) {
            ChatPipeline.collapse();
        }
        if (ChatSearch.matches(message)) {
            ChatAnimation.arrived(message);
        }
        ChatLog.markDirty();
    }

    @Inject(
        method = "addMessageToDisplayQueue",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$filter(
        GuiMessage message,
        CallbackInfo ci
    ) {
        if (!ChatSearch.matches(message)) {
            ci.cancel();
        }
    }

    @Inject(
        method = "addRecentChat",
        at = @At("TAIL")
    )
    private void mmsTweaks$keepHistory(
        String message,
        CallbackInfo ci
    ) {
        ChatLog.markDirty();
    }

    @Inject(
        method = "clearMessages",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$keepMessages(
        boolean history,
        CallbackInfo ci
    ) {
        if (ChatConfig.get().log.vanillaClearing) {
            if (history) {
                ChatLog.archive();
            } else {
                ChatLog.clear();
            }
            return;
        }
        if (!history) {
            ChatLog.clear();
            return;
        }
        minecraft.gui.chatListener().flushQueue();
        messageDeletionQueue.clear();
        ci.cancel();
    }

    @ModifyReturnValue(
        method = "getWidth()I",
        at = @At("RETURN")
    )
    private int mmsTweaks$width(int width) {
        int chosen = ChatConfig.get().layout.width;
        return chosen > 0
            ? chosen
            : width;
    }

    @ModifyReturnValue(
        method = "getHeight()I",
        at = @At("RETURN")
    )
    private int mmsTweaks$height(int height) {
        int chosen = ChatConfig.get().layout.height;
        return chosen > 0 && minecraft.gui.screen() instanceof ChatScreen
            ? chosen
            : height;
    }

    @Inject(
        method = MMS_TWEAKS$RENDER,
        at = @At("HEAD")
    )
    private void mmsTweaks$startHeads(CallbackInfo ci) {
        ChatHeads.rendering(true);
    }

    @Inject(
        method = MMS_TWEAKS$RENDER,
        at = @At("RETURN")
    )
    private void mmsTweaks$endHeads(CallbackInfo ci) {
        ChatHeads.rendering(false);
    }

    @ModifyExpressionValue(
        method = MMS_TWEAKS$RENDER,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/Mth;ceil(F)I",
            ordinal = 0
        )
    )
    private int mmsTweaks$widenForHeads(int width) {
        return width + ChatHeads.lineOffset();
    }

    @ModifyExpressionValue(
        method = MMS_TWEAKS$RENDER,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/Mth;floor(F)I",
            ordinal = 0
        )
    )
    private int mmsTweaks$raise(int chatBottom) {
        return chatBottom - ChatShift.offset();
    }

    @WrapOperation(
        method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V"
        )
    )
    private void mmsTweaks$slide(
        ChatComponent chat,
        ChatComponent.ChatGraphicsAccess access,
        int screenHeight,
        int ticks,
        ChatComponent.DisplayMode mode,
        Operation<Void> original,
        @Local(argsOnly = true) GuiGraphicsExtractor graphics
    ) {
        graphics.pose().translate(
            0.0F,
            ChatAnimation.slide(chatScrollbarPos)
        );
        original.call(
            chat,
            access,
            screenHeight,
            ticks,
            mode
        );
    }

    @WrapOperation(
        method = "forEachLine",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;calculate(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;)F"
        )
    )
    private float mmsTweaks$fadeIn(
        @Coerce Object calculator,
        GuiMessage.Line line,
        Operation<Float> original
    ) {
        return original.call(
            calculator,
            line
        ) * ChatAnimation.opacity(line);
    }
}
