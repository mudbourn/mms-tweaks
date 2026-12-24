package info.mudbourn.mmstweaks.mixin.chathistory;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import info.mudbourn.mmstweaks.client.chat.ChatPipeline;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.util.ArrayListDeque;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {

    @WrapOperation(
        method = "<init>",
        at = @At(
            value = "NEW",
            args = "class=net/minecraft/util/ArrayListDeque"
        )
    )
    private ArrayListDeque<String> mmsTweaks$widenQueue(
        int capacity,
        Operation<ArrayListDeque<String>> original
    ) {
        return original.call(ChatPipeline.limit());
    }

    @ModifyExpressionValue(
        method = {
            "addMessageToDisplayQueue",
            "addMessageToQueue",
            "addRecentChat"
        },
        at = @At(
            value = "CONSTANT",
            args = "intValue=100"
        )
    )
    private int mmsTweaks$widenHistory(int original) {
        return original == 100
            ? ChatPipeline.limit()
            : original;
    }
}
