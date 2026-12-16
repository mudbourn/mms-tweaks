package info.mudbourn.mmstweaks.mixin.ghast;

import info.mudbourn.mmstweaks.ghast.GhastBoost;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HappyGhast.class)
public abstract class HappyGhastMixin {

    @Inject(
        method = "tick",
        at = @At("TAIL")
    )
    private void mmsTweaks$updateRiddenSpeed(CallbackInfo ci) {
        HappyGhast ghast = (HappyGhast) (Object) this;
        if (!ghast.level().isClientSide()) {
            GhastBoost.update(ghast);
        }
    }
}
