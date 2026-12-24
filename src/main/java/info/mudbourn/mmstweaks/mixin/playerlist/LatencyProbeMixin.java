package info.mudbourn.mmstweaks.mixin.playerlist;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class LatencyProbeMixin {

    @Unique
    private static final long MMS_TWEAKS$PERIOD = 1000L;

    @Shadow
    private int latency;

    @Shadow
    private boolean closed;

    @Unique
    private volatile long mmsTweaks$probe;

    @Unique
    private volatile long mmsTweaks$sentAt;

    @Unique
    private volatile boolean mmsTweaks$waiting;

    @Unique
    private boolean mmsTweaks$measured;

    @Shadow
    public abstract void send(Packet<?> packet);

    @Shadow
    protected abstract boolean isSingleplayerOwner();

    @Inject(
        method = "keepConnectionAlive",
        at = @At("TAIL")
    )
    private void mmsTweaks$probeLatency(CallbackInfo ci) {
        long now = Util.getMillis();
        if (this.closed
                || this.mmsTweaks$waiting
                || now - this.mmsTweaks$sentAt < MMS_TWEAKS$PERIOD
                || this.isSingleplayerOwner()) {
            return;
        }

        this.mmsTweaks$probe--;
        this.mmsTweaks$sentAt = now;
        this.mmsTweaks$waiting = true;
        this.send(new ClientboundKeepAlivePacket(this.mmsTweaks$probe));
    }

    @Inject(
        method = "handleKeepAlive",
        at = @At("HEAD"),
        cancellable = true
    )
    private void mmsTweaks$readProbe(
        ServerboundKeepAlivePacket packet,
        CallbackInfo ci
    ) {
        if (packet.getId() >= 0L) {
            return;
        }

        ci.cancel();
        if (!this.mmsTweaks$waiting || packet.getId() != this.mmsTweaks$probe) {
            return;
        }

        int time = (int) (Util.getMillis() - this.mmsTweaks$sentAt);
        this.latency = this.mmsTweaks$measured
            ? (this.latency + time) / 2
            : time;
        this.mmsTweaks$measured = true;
        this.mmsTweaks$waiting = false;
    }
}
