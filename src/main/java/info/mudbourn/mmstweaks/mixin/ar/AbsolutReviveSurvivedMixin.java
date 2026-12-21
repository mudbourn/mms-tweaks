package info.mudbourn.mmstweaks.mixin.ar;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import goetic.mods.absolutrevive.common.damagesystem.PlayerDamageModel;
import info.mudbourn.mmstweaks.DeathAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerDamageModel.class)
public class AbsolutReviveSurvivedMixin {

    @ModifyReturnValue(
        method = "rescueFromCriticalState",
        at = @At("RETURN")
    )
    private boolean mmsTweaks$survivedDowned(
        boolean rescued,
        @Local(argsOnly = true) Player player
    ) {
        if (rescued && player instanceof ServerPlayer survivor) DeathAdvancements.SURVIVE_DOWNED.grant(survivor);

        return rescued;
    }
}
