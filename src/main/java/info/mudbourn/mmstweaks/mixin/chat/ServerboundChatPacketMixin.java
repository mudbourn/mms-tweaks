package info.mudbourn.mmstweaks.mixin.chat;

import info.mudbourn.mmstweaks.chat.UnsignedChat;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerboundChatPacket.class)
public class ServerboundChatPacketMixin {

    @ModifyArg(
        method = "handle(Lnet/minecraft/network/protocol/game/ServerGamePacketListener;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerGamePacketListener;handleChat(Lnet/minecraft/network/protocol/game/ServerboundChatPacket;)V"
        )
    )
    private ServerboundChatPacket mmsTweaks$strip(ServerboundChatPacket packet) {
        return UnsignedChat.strip(packet);
    }
}
