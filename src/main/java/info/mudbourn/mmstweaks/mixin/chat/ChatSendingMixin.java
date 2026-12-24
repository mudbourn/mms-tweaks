package info.mudbourn.mmstweaks.mixin.chat;

import info.mudbourn.mmstweaks.client.chat.ChatSafety;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.SignableCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ChatSendingMixin {

    @Inject(
        method = "sendChat",
        at = @At("HEAD")
    )
    private void mmsTweaks$noteMessage(
        String content,
        CallbackInfo ci
    ) {
        ChatSafety.sending();
    }

    @Inject(
        method = "sendCommand",
        at = @At("HEAD")
    )
    private void mmsTweaks$noteCommand(
        String command,
        CallbackInfo ci
    ) {
        ClientPacketListener connection = (ClientPacketListener) (Object) this;
        if (SignableCommand.hasSignableArguments(connection.getCommands().parse(
            command,
            connection.getSuggestionsProvider()
        ))) {
            ChatSafety.sending();
        }
    }
}
