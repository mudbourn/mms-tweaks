package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.font.GlyphInfo;
import info.mudbourn.mmstweaks.client.chat.ChatHeads;
import net.minecraft.client.gui.font.PlayerGlyphProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerGlyphProvider.class)
public abstract class PlayerGlyphProviderMixin {

    @ModifyExpressionValue(
        method = "<clinit>",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/font/GlyphInfo;simple(F)Lcom/mojang/blaze3d/font/GlyphInfo;"
        )
    )
    private static GlyphInfo mmsTweaks$padHeadInChat(GlyphInfo vanilla) {
        return () -> ChatHeads.rendering()
            ? ChatHeads.width()
            : vanilla.getAdvance();
    }
}
