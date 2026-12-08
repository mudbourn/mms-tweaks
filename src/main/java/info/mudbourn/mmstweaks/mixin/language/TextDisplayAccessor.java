package info.mudbourn.mmstweaks.mixin.language;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Display.TextDisplay.class)
public interface TextDisplayAccessor {

    @Accessor("clientDisplayCache")
    void mmsTweaks$clientDisplayCache(Display.TextDisplay.CachedInfo cache);
}
