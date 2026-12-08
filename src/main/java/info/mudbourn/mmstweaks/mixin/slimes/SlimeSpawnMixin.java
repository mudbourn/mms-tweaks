package info.mudbourn.mmstweaks.mixin.slimes;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slime.class)
public abstract class SlimeSpawnMixin {

    @Inject(
        method = "checkSlimeSpawnRules",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void mmsTweaks$noFlatSlimes(
        EntityType<Slime> type,
        LevelAccessor level,
        EntitySpawnReason reason,
        BlockPos pos,
        RandomSource random,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if ((reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION)
            && level instanceof ServerLevelAccessor accessor
            && accessor.getLevel().getChunkSource().getGenerator() instanceof FlatLevelSource) {
            cir.setReturnValue(false);
        }
    }
}
