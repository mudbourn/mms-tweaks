package info.mudbourn.mmstweaks.mixin;

import info.mudbourn.mmstweaks.client.ChatEmoji;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatScreen.class)
public class ChatEmojiMixin {

    @ModifyVariable(
        method = "handleChatInput",
        at = @At("HEAD"),
        argsOnly = true
    )
    private String mmsTweaks$expandEmoji(String message) {
        return message.startsWith("/") ? message : ChatEmoji.replace(message);
    }
}
