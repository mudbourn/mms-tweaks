package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.suggestion.Suggestion;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.Rect2i;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.CommandSuggestions$SuggestionsList")
public abstract class SuggestionHeadsMixin {

    @Shadow
    @Final
    private Rect2i rect;

    @Shadow
    @Final
    private List<Suggestion> suggestionList;

    @Inject(
        method = "<init>",
        at = @At("RETURN")
    )
    private void mmsTweaks$makeRoom(CallbackInfo ci) {
        if (rect.getX() - 11 < 3
                && suggestionList.stream().anyMatch(suggestion -> mmsTweaks$player(suggestion.getText()) != null)) {
            rect.setPosition(
                14,
                rect.getY()
            );
        }
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V",
            ordinal = 4
        )
    )
    private void mmsTweaks$widenRow(
        GuiGraphicsExtractor graphics,
        int x0,
        int y0,
        int x1,
        int y1,
        int color,
        Operation<Void> original,
        @Local Suggestion suggestion
    ) {
        original.call(
            graphics,
            mmsTweaks$player(suggestion.getText()) == null
                ? x0
                : x0 - 11,
            y0,
            x1,
            y1,
            color
        );
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"
        )
    )
    private void mmsTweaks$drawHead(
        GuiGraphicsExtractor graphics,
        Font font,
        String text,
        int x,
        int y,
        int color,
        Operation<Void> original
    ) {
        PlayerInfo info = mmsTweaks$player(text);
        if (info != null) {
            PlayerFaceExtractor.extractRenderState(
                graphics,
                info.getSkin().body().texturePath(),
                x - 10,
                y,
                8,
                info.showHat(),
                false,
                -1
            );
        }
        original.call(
            graphics,
            font,
            text,
            x,
            y,
            color
        );
    }

    @Unique
    private static @Nullable PlayerInfo mmsTweaks$player(String name) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null
            ? null
            : connection.getPlayerInfo(name);
    }
}
