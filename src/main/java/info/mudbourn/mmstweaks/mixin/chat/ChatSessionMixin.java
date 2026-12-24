package info.mudbourn.mmstweaks.mixin.chat;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ChatSessionMixin {

    @Inject(
        method = "handleChatSessionUpdate",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$ignoreSession(CallbackInfo ci) {
        ci.cancel();
    }
}
