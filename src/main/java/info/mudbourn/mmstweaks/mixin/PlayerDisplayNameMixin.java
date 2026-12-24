package info.mudbourn.mmstweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import info.mudbourn.mmstweaks.command.state.Names;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public class PlayerDisplayNameMixin {

    @ModifyExpressionValue(
        method = "getDisplayName",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getName()Lnet/minecraft/network/chat/Component;"
        )
    )
    private Component mmsTweaks$nick(Component name) {
        if ((Object) this instanceof ServerPlayer player) {
            Component nick = Names.nick(player);
            if (nick != null) {
                return nick;
            }
        }
        return name;
    }
}
