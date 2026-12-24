package info.mudbourn.mmstweaks.net;

import info.mudbourn.mmstweaks.MmsTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ChatReportsOff() implements CustomPacketPayload {

    public static final Type<ChatReportsOff> TYPE = new Type<>(MmsTweaks.id("chat_reports_off"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChatReportsOff> CODEC = StreamCodec.unit(
        new ChatReportsOff()
    );

    @Override
    public Type<ChatReportsOff> type() {
        return TYPE;
    }
}
