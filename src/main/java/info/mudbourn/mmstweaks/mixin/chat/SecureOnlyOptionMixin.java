package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Options.class)
public abstract class SecureOnlyOptionMixin {

    @Unique
    private OptionInstance<Boolean> mmsTweaks$locked;

    @ModifyReturnValue(
        method = "onlyShowSecureChat",
        at = @At("RETURN")
    )
    private OptionInstance<Boolean> mmsTweaks$lockOff(OptionInstance<Boolean> vanilla) {
        if (mmsTweaks$locked == null) {
            mmsTweaks$locked = new OptionInstance<>(
                "options.onlyShowSecureChat",
                OptionInstance.cachedConstantTooltip(Component.translatable("mms_tweaks.chat.safety.secure_only")),
                OptionInstance.BOOLEAN_TO_STRING,
                new OptionInstance.Enum<>(
                    List.of(false),
                    Codec.BOOL
                ),
                false,
                value -> {
                }
            );
        }
        return mmsTweaks$locked;
    }
}
