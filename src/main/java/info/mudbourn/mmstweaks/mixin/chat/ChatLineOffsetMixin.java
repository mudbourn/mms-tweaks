package info.mudbourn.mmstweaks.mixin.chat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import info.mudbourn.mmstweaks.client.chat.ChatHeads;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$1")
public abstract class ChatLineOffsetMixin {

    @WrapOperation(
        method = "accept(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;handleMessage(IFLnet/minecraft/util/FormattedCharSequence;)Z"
        )
    )
    private boolean mmsTweaks$indentText(
        ChatComponent.ChatGraphicsAccess graphics,
        int textTop,
        float alpha,
        FormattedCharSequence content,
        Operation<Boolean> original
    ) {
        int offset = mmsTweaks$offset(content);
        graphics.updatePose(pose -> pose.translate(
            offset,
            0.0F
        ));
        boolean hovered = original.call(
            graphics,
            textTop,
            alpha,
            content
        );
        graphics.updatePose(pose -> pose.translate(
            -offset,
            0.0F
        ));
        return hovered;
    }

    @WrapOperation(
        method = "accept(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;handleTagIcon(IIZLnet/minecraft/client/multiplayer/chat/GuiMessageTag;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag$Icon;)V"
        )
    )
    private void mmsTweaks$indentIcon(
        ChatComponent.ChatGraphicsAccess graphics,
        int left,
        int bottom,
        boolean forceVisible,
        GuiMessageTag tag,
        GuiMessageTag.Icon icon,
        Operation<Void> original,
        @Local(argsOnly = true) GuiMessage.Line line
    ) {
        int offset = mmsTweaks$offset(line.content());
        graphics.updatePose(pose -> pose.translate(
            offset,
            0.0F
        ));
        original.call(
            graphics,
            left,
            bottom,
            forceVisible,
            tag,
            icon
        );
        graphics.updatePose(pose -> pose.translate(
            -offset,
            0.0F
        ));
    }

    @Unique
    private static int mmsTweaks$offset(FormattedCharSequence content) {
        int offset = ChatHeads.lineOffset();
        if (offset == 0) {
            return 0;
        }
        boolean headless = content.accept(
            (index, style, codepoint) -> !(style.getFont() instanceof FontDescription.PlayerSprite)
        );
        return headless
            ? offset
            : 0;
    }
}
