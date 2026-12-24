package info.mudbourn.mmstweaks.mixin.playerlist;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import info.mudbourn.mmstweaks.playerlist.PlayerListConfig;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
public abstract class HudMixin {

    @ModifyExpressionValue(
        method = "extractTabList",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"
        )
    )
    private boolean mmsTweaks$showAlone(boolean local) {
        return local && !PlayerListConfig.get().showInSingleplayer;
    }
}
