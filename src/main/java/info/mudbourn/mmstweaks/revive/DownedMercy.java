package info.mudbourn.mmstweaks.revive;

import goetic.mods.absolutrevive.common.EventHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class DownedMercy {

    private static final TagKey<EntityType<?>> IGNORES_DOWNED = TagKey.create(
        Registries.ENTITY_TYPE,
        Identifier.fromNamespaceAndPath("mms_tweaks", "revive_ignores_downed")
    );

    private DownedMercy() {}

    public static boolean spares(ServerPlayer player) {
        return EventHandler.isUnconscious(player);
    }

    public static boolean ignores(Mob mob) {
        return mob.typeHolder().is(IGNORES_DOWNED);
    }

    public static boolean shields(LivingEntity attacker, LivingEntity target) {
        return attacker instanceof Mob mob
            && target instanceof ServerPlayer player
            && !ignores(mob)
            && spares(player);
    }
}
