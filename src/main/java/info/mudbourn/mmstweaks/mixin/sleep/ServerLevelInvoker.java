package info.mudbourn.mmstweaks.mixin.sleep;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerLevel.class)
public interface ServerLevelInvoker {

    @Invoker("advanceWeatherCycle")
    void mmsTweaks$advanceWeatherCycle();

    @Invoker("wakeUpAllPlayers")
    void mmsTweaks$wakeUpAllPlayers();
}
