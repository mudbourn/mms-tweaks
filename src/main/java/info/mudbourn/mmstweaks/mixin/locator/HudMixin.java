package info.mudbourn.mmstweaks.mixin.locator;

import info.mudbourn.mmstweaks.client.locator.LocatorBorderRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @ModifyVariable(
        method = "nextContextualInfoState",
        at = @At("STORE"),
        ordinal = 0
    )
    private boolean mmsTweaks$locatorStateOff(boolean original) {
        return false;
    }

    @Inject(
        method = "extractHotbarAndDecorations",
        at = @At("TAIL")
    )
    private void mmsTweaks$renderLocatorBorder(
        GuiGraphicsExtractor graphics,
        DeltaTracker delta,
        CallbackInfo ci
    ) {
        if (this.minecraft.player != null && this.minecraft.player.connection.getWaypointManager().hasWaypoints()) {
            LocatorBorderRenderer.render(
                this.minecraft,
                graphics,
                delta
            );
        }
    }
}
