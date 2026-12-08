package info.mudbourn.mmstweaks.ghast;

import info.mudbourn.mmstweaks.MmsTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record GhastSprint(boolean sprinting) implements CustomPacketPayload {

    public static final Type<GhastSprint> TYPE = new Type<>(MmsTweaks.id("ghast_sprint"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GhastSprint> CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        GhastSprint::sprinting,
        GhastSprint::new
    );

    @Override
    public Type<GhastSprint> type() {
        return TYPE;
    }
}
