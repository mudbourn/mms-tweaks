package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import info.mudbourn.mmstweaks.client.chat.ChatConfig;
import info.mudbourn.mmstweaks.client.chat.ChatHeads;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.font.PlayerGlyphProvider$Instance")
public abstract class PlayerHeadSpriteMixin {

    private static final String QUAD = "Lnet/minecraft/client/gui/font/PlayerGlyphProvider$Instance;renderQuad("
        + "Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/vertex/VertexConsumer;IFFFFFIFFIIII)V";

    @Shadow
    @Final
    private int shadowColor;

    @Unique
    private boolean mmsTweaks$flat;

    @Unique
    private float mmsTweaks$depth;

    @Inject(
        method = "<init>",
        at = @At("TAIL")
    )
    private void mmsTweaks$capture(CallbackInfo ci) {
        if (ChatHeads.rendering()) {
            mmsTweaks$flat = !ChatConfig.get().heads.shadow;
            mmsTweaks$depth = ChatConfig.get().heads.threeDeeNess;
        }
    }

    @ModifyReturnValue(
        method = "shadowColor",
        at = @At("RETURN")
    )
    private int mmsTweaks$dropShadow(int color) {
        return mmsTweaks$flat
            ? 0
            : color;
    }

    @ModifyReturnValue(
        method = "y",
        at = @At("RETURN")
    )
    private float mmsTweaks$centerWithoutShadow(float y) {
        return mmsTweaks$flat && shadowColor != 0
            ? y + 1.0F
            : y;
    }

    @ModifyArg(
        method = "renderSprite",
        at = @At(
            value = "INVOKE",
            target = QUAD,
            ordinal = 0
        ),
        index = 3
    )
    private float mmsTweaks$faceLeft(float x0) {
        return x0 + mmsTweaks$depth;
    }

    @ModifyArg(
        method = "renderSprite",
        at = @At(
            value = "INVOKE",
            target = QUAD,
            ordinal = 0
        ),
        index = 4
    )
    private float mmsTweaks$faceRight(float x1) {
        return x1 + mmsTweaks$depth;
    }

    @ModifyArg(
        method = "renderSprite",
        at = @At(
            value = "INVOKE",
            target = QUAD,
            ordinal = 1
        ),
        index = 4
    )
    private float mmsTweaks$hatRight(float x1) {
        return x1 + 2.0F * mmsTweaks$depth;
    }

    @ModifyArg(
        method = "renderSprite",
        at = @At(
            value = "INVOKE",
            target = QUAD,
            ordinal = 1
        ),
        index = 5
    )
    private float mmsTweaks$hatTop(float y0) {
        return y0 - mmsTweaks$depth;
    }

    @ModifyArg(
        method = "renderSprite",
        at = @At(
            value = "INVOKE",
            target = QUAD,
            ordinal = 1
        ),
        index = 6
    )
    private float mmsTweaks$hatBottom(float y1) {
        return y1 + mmsTweaks$depth;
    }
}
