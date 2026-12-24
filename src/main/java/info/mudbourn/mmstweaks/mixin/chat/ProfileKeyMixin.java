package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import info.mudbourn.mmstweaks.client.chat.ChatSafety;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class ProfileKeyMixin {

    @ModifyReturnValue(
        method = "getProfileKeyPairManager",
        at = @At("RETURN")
    )
    private ProfileKeyPairManager mmsTweaks$onlyWhenSigning(ProfileKeyPairManager manager) {
        return ChatSafety.signs()
            ? manager
            : ProfileKeyPairManager.EMPTY_KEY_MANAGER;
    }
}
