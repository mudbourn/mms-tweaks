package info.mudbourn.mmstweaks.mixin.anvil;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayer.class)
public interface ServerPlayerAccessor {

    @Accessor("lastSentExp")
    void mmsTweaks$setLastSentExp(int value);
}
