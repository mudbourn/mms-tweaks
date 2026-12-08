package info.mudbourn.mmstweaks.mixin.inventory;

import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class ContainerClickResyncMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleContainerClick", at = @At("TAIL"))
    private void mmsTweaks$resync(
        ServerboundContainerClickPacket packet,
        CallbackInfo ci
    ) {
        if (packet.containerInput() == ContainerInput.QUICK_CRAFT) {
            return;
        }
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId == packet.containerId()) {
            menu.broadcastFullState();
        }
    }
}
