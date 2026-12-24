package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiMessageTag.class)
public abstract class GuiMessageTagMixin {

    @ModifyReturnValue(
        method = {
            "system",
            "systemSinglePlayer"
        },
        at = @At("RETURN")
    )
    private static GuiMessageTag mmsTweaks$hideSystem(GuiMessageTag tag) {
        return ChatConfig.get().safety.hideSystemIndicators
            ? null
            : tag;
    }
}
