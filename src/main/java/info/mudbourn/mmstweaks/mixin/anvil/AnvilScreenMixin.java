package info.mudbourn.mmstweaks.mixin.anvil;

import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin {

    @ModifyConstant(
        method = "extractLabels",
        constant = @Constant(intValue = 40)
    )
    private int mmsTweaks$noLimit(int limit) {
        return Integer.MAX_VALUE;
    }
}
