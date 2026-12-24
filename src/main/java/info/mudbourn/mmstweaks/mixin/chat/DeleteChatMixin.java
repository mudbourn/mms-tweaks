package info.mudbourn.mmstweaks.mixin.chat;

import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDeleteChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class DeleteChatMixin {

    @Inject(
        method = "handleDeleteChat",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$keepDeleted(
        ClientboundDeleteChatPacket packet,
        CallbackInfo ci
    ) {
        if (ChatConfig.get().log.hidePacket) {
            ci.cancel();
        }
    }
}
