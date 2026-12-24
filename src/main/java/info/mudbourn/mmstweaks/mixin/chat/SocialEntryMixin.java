package info.mudbourn.mmstweaks.mixin.chat;

import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import info.mudbourn.mmstweaks.client.chat.ChatSafety;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.social.PlayerEntry;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntry.class)
public abstract class SocialEntryMixin {

    @Shadow
    @Final
    private static WidgetSprites REPORT_BUTTON_SPRITES;

    @Shadow
    @Final
    private List<AbstractWidget> children;

    @Shadow
    @Mutable
    private @Nullable Button reportButton;

    @Inject(
        method = "<init>",
        at = @At("RETURN")
    )
    private void mmsTweaks$disableReporting(
        Minecraft client,
        SocialInteractionsScreen screen,
        UUID id,
        String name,
        Supplier<PlayerSkin> skin,
        boolean reportable,
        CallbackInfo ci
    ) {
        boolean hide = ChatConfig.get().safety.alwaysHideReportButton;
        if (reportButton == null || !hide && !ChatSafety.level().secure()) {
            return;
        }
        int index = children.indexOf(reportButton);
        ImageButton replacement = new ImageButton(
            0,
            0,
            20,
            20,
            REPORT_BUTTON_SPRITES,
            button -> {
            },
            Component.translatable("gui.socialInteractions.report")
        );
        replacement.active = false;
        replacement.visible = !hide;
        replacement.setTooltip(Tooltip.create(Component.translatable("mms_tweaks.chat.safety.no_reporting")));
        replacement.setTooltipDelay(Duration.ofMillis(500L));
        reportButton = replacement;
        if (index >= 0) {
            children.set(
                index,
                replacement
            );
        }
    }
}
