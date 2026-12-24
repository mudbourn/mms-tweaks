package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.authlib.GameProfile;
import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import info.mudbourn.mmstweaks.client.chat.ChatHeads;
import info.mudbourn.mmstweaks.client.chat.ChatSender;
import java.util.UUID;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatListener.class)
public abstract class ChatListenerMixin {

    @ModifyReturnValue(
        method = "guessChatUUID",
        at = @At("RETURN")
    )
    private UUID mmsTweaks$sender(
        UUID guessed,
        @Local(argsOnly = true) Component message
    ) {
        UUID sender = ChatSender.of(message);
        return sender == null
            ? guessed
            : sender;
    }

    @WrapOperation(
        method = "showMessageToPlayer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;addPlayerMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"
        )
    )
    private void mmsTweaks$playerHead(
        ChatComponent chat,
        Component message,
        MessageSignature signature,
        GuiMessageTag tag,
        Operation<Void> original,
        @Local(argsOnly = true) GameProfile sender
    ) {
        original.call(
            chat,
            ChatHeads.added(
                message,
                sender.id()
            ),
            signature,
            tag
        );
    }

    @WrapOperation(
        method = "lambda$handleDisguisedChatMessage$0",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;addPlayerMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"
        )
    )
    private void mmsTweaks$disguisedHead(
        ChatComponent chat,
        Component message,
        MessageSignature signature,
        GuiMessageTag tag,
        Operation<Void> original
    ) {
        original.call(
            chat,
            ChatHeads.added(
                message,
                null
            ),
            signature,
            tag
        );
    }

    @WrapOperation(
        method = "handleSystemMessage",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;addServerSystemMessage(Lnet/minecraft/network/chat/Component;)V"
        )
    )
    private void mmsTweaks$systemHead(
        ChatComponent chat,
        Component message,
        Operation<Void> original
    ) {
        UUID sender = ChatSender.of(message);
        original.call(
            chat,
            sender != null || ChatConfig.get().heads.handleSystemMessages
                ? ChatHeads.added(
                    message,
                    sender
                )
                : message
        );
    }
}
