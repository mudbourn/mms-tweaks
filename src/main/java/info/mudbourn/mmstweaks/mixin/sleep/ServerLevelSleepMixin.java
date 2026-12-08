package info.mudbourn.mmstweaks.mixin.sleep;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelSleepMixin {

    @ModifyExpressionValue(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"
        )
    )
    private boolean mmsTweaks$noVanillaSkip(boolean original) {
        return false;
    }

    @Inject(
        method = "announceSleepStatus",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$tally(CallbackInfo ci) {
        ci.cancel();

        ServerLevel level = (ServerLevel) (Object) this;
        if (!level.canSleepThroughNights() || level.players().size() < 2) {
            return;
        }

        int inBed = 0;
        int asleep = 0;
        for (ServerPlayer player : level.players()) {
            if (player.isSleeping()) {
                inBed++;
                if (player.getSleepTimer() >= 100) {
                    asleep++;
                }
            }
        }

        if (asleep > 0 && inBed > 0) {
            return;
        }

        ChatFormatting color = inBed == 0 ? ChatFormatting.DARK_GRAY : ChatFormatting.YELLOW;
        Component message = Component.literal(inBed + "/" + level.players().size() + " players sleeping.").withStyle(color);
        for (ServerPlayer player : level.players()) {
            player.sendOverlayMessage(message);
        }
    }
}
