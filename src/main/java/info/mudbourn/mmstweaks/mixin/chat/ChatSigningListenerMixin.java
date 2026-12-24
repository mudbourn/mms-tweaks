package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import info.mudbourn.mmstweaks.client.chat.ChatSafety;
import java.time.Instant;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.client.multiplayer.chat.ChatTrustLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatListener.class)
public abstract class ChatSigningListenerMixin {

    @WrapMethod(method = "handleSystemMessage")
    private void mmsTweaks$answerSigningRequest(
        Component message,
        boolean remote,
        Operation<Void> original
    ) {
        boolean request = remote
            && message.getContents() instanceof TranslatableContents contents
            && contents.getKey().equals("chat.disabled.missingProfileKey");
        Component shown = request
            ? ChatSafety.signingRequested()
            : message;
        if (shown != null) {
            original.call(
                shown,
                remote
            );
        }
    }

    @ModifyReturnValue(
        method = "evaluateTrustLevel",
        at = @At("RETURN")
    )
    private ChatTrustLevel mmsTweaks$hideIndicators(
        ChatTrustLevel trust,
        PlayerChatMessage message,
        Component decorated,
        Instant received
    ) {
        if (message.hasSignature()) {
            ChatSafety.signedReceived();
        }
        ChatConfig.Safety config = ChatConfig.get().safety;
        boolean hidden = trust == ChatTrustLevel.NOT_SECURE && config.hideInsecureIndicators
            || trust == ChatTrustLevel.MODIFIED && config.hideModifiedIndicators;
        return hidden
            ? ChatTrustLevel.SECURE
            : trust;
    }
}
