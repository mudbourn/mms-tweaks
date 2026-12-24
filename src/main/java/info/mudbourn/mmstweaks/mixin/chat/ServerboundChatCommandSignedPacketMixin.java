package info.mudbourn.mmstweaks.mixin.chat;

import info.mudbourn.mmstweaks.chat.UnsignedChat;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerboundChatCommandSignedPacket.class)
public class ServerboundChatCommandSignedPacketMixin {

    @ModifyArg(
        method = "handle(Lnet/minecraft/network/protocol/game/ServerGamePacketListener;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerGamePacketListener;handleSignedChatCommand(Lnet/minecraft/network/protocol/game/ServerboundChatCommandSignedPacket;)V"
        )
    )
    private ServerboundChatCommandSignedPacket mmsTweaks$strip(ServerboundChatCommandSignedPacket packet) {
        return UnsignedChat.strip(packet);
    }
}
