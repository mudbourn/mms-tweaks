package info.mudbourn.mmstweaks.mixin.language;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import info.mudbourn.mmstweaks.client.language.LanguageSwap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LanguageSelectScreen.class)
public abstract class LanguageSelectScreenMixin {

    @WrapOperation(
        method = "onDone",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;"
        )
    )
    private CompletableFuture<Void> mmsTweaks$reloadOnlyLanguages(
        Minecraft minecraft,
        Operation<CompletableFuture<Void>> original
    ) {
        minecraft.options.save();
        LanguageSwap.reloadLanguages();
        return CompletableFuture.completedFuture(null);
    }
}
