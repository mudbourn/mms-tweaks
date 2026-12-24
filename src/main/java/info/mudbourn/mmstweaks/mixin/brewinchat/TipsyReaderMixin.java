package info.mudbourn.mmstweaks.mixin.brewinchat;

import info.mudbourn.mmstweaks.client.chat.TipsyChat;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatListener.class)
public abstract class TipsyReaderMixin {

    @ModifyVariable(
        method = "handleSystemMessage",
        at = @At("HEAD"),
        argsOnly = true
    )
    private Component mmsTweaks$scramble(Component message) {
        return TipsyChat.scramble(message);
    }
}
