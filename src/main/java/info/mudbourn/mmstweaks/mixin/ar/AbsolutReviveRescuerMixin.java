package info.mudbourn.mmstweaks.mixin.ar;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import goetic.mods.absolutrevive.common.EventHandler;
import info.mudbourn.mmstweaks.DeathAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EventHandler.class)
public class AbsolutReviveRescuerMixin {

    @ModifyExpressionValue(
        method = "completeRescue",
        at = @At(
            value = "INVOKE",
            target = "Lgoetic/mods/absolutrevive/common/damagesystem/PlayerDamageModel;rescueFromCriticalState(Lnet/minecraft/world/entity/player/Player;)Z"
        )
    )
    private static boolean mmsTweaks$revivedTeammate(
        boolean rescued,
        @Local(argsOnly = true) ServerPlayer rescuer
    ) {
        if (rescued) DeathAdvancements.REVIVE_TEAMMATE.grant(rescuer);

        return rescued;
    }
}
