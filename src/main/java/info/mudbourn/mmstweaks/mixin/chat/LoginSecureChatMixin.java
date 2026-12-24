package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import info.mudbourn.mmstweaks.client.chat.SecureChat;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class LoginSecureChatMixin {

    @Inject(
        method = "handleLogin",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
            shift = At.Shift.AFTER
        )
    )
    private void mmsTweaks$noteEnforcement(
        ClientboundLoginPacket packet,
        CallbackInfo ci
    ) {
        SecureChat.enforced(packet.enforcesSecureChat());
    }

    @WrapWithCondition(
        method = "handleLogin",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;addToast(Lnet/minecraft/client/gui/components/toasts/Toast;)V"
        )
    )
    private boolean mmsTweaks$hideUnsecureWarning(
        ToastManager manager,
        Toast toast
    ) {
        return false;
    }
}
