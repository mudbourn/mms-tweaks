package info.mudbourn.mmstweaks.mixin.chat;

import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatOptionsScreen.class)
public abstract class SecureOnlyWidgetMixin extends OptionsSubScreen {

    private SecureOnlyWidgetMixin(
        Screen lastScreen,
        Options options,
        Component title
    ) {
        super(
            lastScreen,
            options,
            title
        );
    }

    @Inject(
        method = "addOptions",
        at = @At("TAIL")
    )
    private void mmsTweaks$grayOut(CallbackInfo ci) {
        AbstractWidget widget = list.findOption(options.onlyShowSecureChat());
        if (widget != null) {
            widget.active = false;
        }
    }
}
