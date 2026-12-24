package info.mudbourn.mmstweaks.mixin.playerlist;

import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(PlayerList.class)
public abstract class LatencyBroadcastMixin {

    @ModifyConstant(
        method = "tick",
        constant = @Constant(intValue = 600)
    )
    private int mmsTweaks$everySecond(int period) {
        return 20;
    }
}
