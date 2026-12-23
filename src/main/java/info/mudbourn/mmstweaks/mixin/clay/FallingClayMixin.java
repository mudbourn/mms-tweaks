package info.mudbourn.mmstweaks.mixin.clay;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Function;
import net.minecraft.references.BlockItemId;
import net.minecraft.references.BlockItemIds;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Blocks.class)
public abstract class FallingClayMixin {

    @Shadow
    private static Block register(
        BlockItemId id,
        Function<BlockBehaviour.Properties, Block> factory,
        BlockBehaviour.Properties properties
    ) {
        throw new AssertionError();
    }

    @WrapOperation(
        method = "<clinit>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Blocks;register(Lnet/minecraft/references/BlockItemId;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;"
        )
    )
    private static Block mmsTweaks$fallingClay(
        BlockItemId id,
        BlockBehaviour.Properties properties,
        Operation<Block> original
    ) {
        if (id != BlockItemIds.CLAY) {
            return original.call(
                id,
                properties
            );
        }
        return register(
            id,
            props -> new ColoredFallingBlock(
                new ColorRGBA(0xFFA4A8B8),
                props
            ),
            properties
        );
    }
}
