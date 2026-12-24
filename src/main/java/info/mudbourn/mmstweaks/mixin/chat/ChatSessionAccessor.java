package info.mudbourn.mmstweaks.mixin.chat;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.LocalChatSession;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPacketListener.class)
public interface ChatSessionAccessor {

    @Accessor("chatSession")
    @Nullable LocalChatSession mmsTweaks$chatSession();
}
