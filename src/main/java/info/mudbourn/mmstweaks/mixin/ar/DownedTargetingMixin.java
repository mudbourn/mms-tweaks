package info.mudbourn.mmstweaks.mixin.ar;

import info.mudbourn.mmstweaks.revive.DownedMercy;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetingConditions.class)
public class DownedTargetingMixin {

    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void mmsTweaks$skipDowned(
        ServerLevel level,
        @Nullable LivingEntity attacker,
        LivingEntity target,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (attacker != null && DownedMercy.shields(attacker, target)) {
            cir.setReturnValue(false);
        }
    }
}
