package info.mudbourn.mmstweaks.mixin.anvil;

import com.llamalad7.mixinextras.sugar.Local;
import info.mudbourn.mmstweaks.anvil.AnvilCosts;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Shadow
    @Final
    private DataSlot cost;

    @ModifyConstant(
        method = "createResult",
        constant = @Constant(
            intValue = 40,
            ordinal = 1
        )
    )
    private int mmsTweaks$noRenameLimit(int limit) {
        return Integer.MAX_VALUE;
    }

    @ModifyConstant(
        method = "createResult",
        constant = @Constant(
            intValue = 40,
            ordinal = 2
        )
    )
    private int mmsTweaks$noLimit(int limit) {
        return Integer.MAX_VALUE;
    }

    @ModifyConstant(
        method = "createResult",
        constant = @Constant(intValue = 39)
    )
    private int mmsTweaks$noRenameCap(int cap) {
        return Integer.MAX_VALUE - 1;
    }

    @Inject(
        method = "createResult",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/DataSlot;get()I",
            ordinal = 0
        )
    )
    private void mmsTweaks$cheapRename(CallbackInfo ci) {
        this.cost.set(1);
    }

    @ModifyArg(
        method = "onTake",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;giveExperienceLevels(I)V"
        ),
        index = 0
    )
    private int mmsTweaks$flattenCost(
        int negativeLevelCost,
        @Local(argsOnly = true) Player player
    ) {
        AnvilCosts.spendLevels(
            player,
            -negativeLevelCost
        );
        return 0;
    }
}
