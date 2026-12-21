package info.mudbourn.mmstweaks.net;

import info.mudbourn.mmstweaks.MmsTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RoundsQuipSeen() implements CustomPacketPayload {

    public static final Type<RoundsQuipSeen> TYPE = new Type<>(MmsTweaks.id("rounds_quip_seen"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RoundsQuipSeen> CODEC = StreamCodec.unit(new RoundsQuipSeen());

    @Override
    public Type<RoundsQuipSeen> type() {
        return TYPE;
    }
}
