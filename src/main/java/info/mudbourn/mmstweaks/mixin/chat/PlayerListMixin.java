package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    @ModifyReturnValue(
        method = "verifyChatTrusted",
        at = @At("RETURN")
    )
    private boolean mmsTweaks$verifyChatTrusted(boolean original) {
        return true;
    }
}
