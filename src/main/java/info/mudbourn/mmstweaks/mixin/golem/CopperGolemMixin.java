package info.mudbourn.mmstweaks.mixin.golem;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import info.mudbourn.mmstweaks.golem.LastItemHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CopperGolem.class)
public abstract class CopperGolemMixin implements LastItemHolder {

    @Unique
    private ItemStack mmsTweaks$lastItemStack = ItemStack.EMPTY;

    @Override
    public ItemStack mmsTweaks$getLastItemStack() {
        return this.mmsTweaks$lastItemStack;
    }

    @Override
    public void mmsTweaks$setLastItemStack(ItemStack stack) {
        this.mmsTweaks$lastItemStack = stack;
    }

    @Inject(
        method = "mobInteract",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/golem/CopperGolem;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V",
            shift = At.Shift.AFTER
        )
    )
    private void mmsTweaks$forgetLastItem(CallbackInfoReturnable<InteractionResult> cir) {
        this.mmsTweaks$lastItemStack = ItemStack.EMPTY;
    }

    @Inject(
        method = "setupAnimationStates",
        at = @At("HEAD")
    )
    private void mmsTweaks$speedUpAnimations(CallbackInfo ci) {
        CopperGolem golem = (CopperGolem) (Object) this;

        mmsTweaks$speedUp(golem.getIdleAnimationState());
        mmsTweaks$speedUp(golem.getInteractionGetItemAnimationState());
        mmsTweaks$speedUp(golem.getInteractionGetNoItemAnimationState());
        mmsTweaks$speedUp(golem.getInteractionDropItemAnimationState());
        mmsTweaks$speedUp(golem.getInteractionDropNoItemAnimationState());
    }

    @ModifyExpressionValue(
        method = "setupAnimationStates",
        at = @At(
            value = "CONSTANT",
            args = "floatValue=10.0F"
        )
    )
    private float mmsTweaks$headSpinDelay(float original) {
        return 5.0F;
    }

    @ModifyExpressionValue(
        method = "setupAnimationStates",
        at = @At(
            value = "CONSTANT",
            args = "intValue=200"
        )
    )
    private int mmsTweaks$idleMin(int original) {
        return 100;
    }

    @ModifyExpressionValue(
        method = "setupAnimationStates",
        at = @At(
            value = "CONSTANT",
            args = "intValue=240"
        )
    )
    private int mmsTweaks$idleMax(int original) {
        return 120;
    }

    @Unique
    private static void mmsTweaks$speedUp(AnimationState state) {
        if (state.isStarted()) {
            state.fastForward(
                1,
                1.0F
            );
        }
    }
}
