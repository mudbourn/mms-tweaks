package info.mudbourn.mmstweaks.mixin.chat;

import info.mudbourn.mmstweaks.chat.UnsignedChat;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class UnsignedSendMixin {

    @ModifyVariable(
        method = {
            "send(Lnet/minecraft/network/protocol/Packet;)V",
            "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V"
        },
        at = @At("HEAD"),
        argsOnly = true
    )
    private Packet<?> mmsTweaks$systemChat(Packet<?> packet) {
        return UnsignedChat.system(packet);
    }
}
