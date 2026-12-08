package info.mudbourn.mmstweaks.mixin.anvil;

import info.mudbourn.mmstweaks.anvil.AnvilCosts;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerEnchantMixin {

    @Shadow
    protected int enchantmentSeed;

    @Inject(
        method = "onEnchantmentPerformed",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$flattenCost(
        ItemStack itemStack,
        int enchantmentCost,
        CallbackInfo ci
    ) {
        Player self = (Player) (Object) this;
        AnvilCosts.spendLevels(
            self,
            Math.min(
                enchantmentCost,
                self.experienceLevel
            )
        );
        this.enchantmentSeed = self.getRandom().nextInt();
        ci.cancel();
    }
}
