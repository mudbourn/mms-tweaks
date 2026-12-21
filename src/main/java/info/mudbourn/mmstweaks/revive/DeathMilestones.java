package info.mudbourn.mmstweaks.revive;

import info.mudbourn.mmstweaks.DeathAdvancements;
import info.mudbourn.mmstweaks.net.RoundsQuipSeen;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

public final class DeathMilestones {

    private static final Map<UUID, Integer> NIGHTS_AT_DEATH = new HashMap<>();

    private DeathMilestones() {}

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                died(player);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> NIGHTS_AT_DEATH.clear());

        ServerPlayNetworking.registerGlobalReceiver(
            RoundsQuipSeen.TYPE,
            (payload, context) -> sawRounds(context.player())
        );
    }

    private static void died(ServerPlayer player) {
        NIGHTS_AT_DEATH.put(
            player.getUUID(),
            NightsSurvived.count(player)
        );

        int deaths = player.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));

        DeathAdvancements.DEATH_1.grant(player);

        if (deaths >= 10) DeathAdvancements.DEATH_10.grant(player);

        if (deaths >= 50) DeathAdvancements.DEATH_50.grant(player);

        if (deaths >= 100) DeathAdvancements.DEATH_100.grant(player);
    }

    private static void sawRounds(ServerPlayer player) {
        Integer nights = NIGHTS_AT_DEATH.remove(player.getUUID());

        if (nights == null) return;

        switch (nights) {
            case 67, 69 -> DeathAdvancements.FUNNY_NUMBER.grant(player);
            case 68 -> DeathAdvancements.UNFUNNY_NUMBER.grant(player);
            default -> {}
        }
    }
}
