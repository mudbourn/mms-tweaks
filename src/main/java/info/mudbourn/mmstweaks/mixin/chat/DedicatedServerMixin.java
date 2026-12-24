package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DedicatedServer.class)
public abstract class DedicatedServerMixin {

    @ModifyReturnValue(
        method = "enforceSecureProfile",
        at = @At("RETURN")
    )
    private boolean mmsTweaks$enforceSecureProfile(boolean original) {
        return false;
    }
}
