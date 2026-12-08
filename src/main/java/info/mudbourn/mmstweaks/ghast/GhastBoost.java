package info.mudbourn.mmstweaks.ghast;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import info.mudbourn.mmstweaks.MmsTweaks;

public final class GhastBoost {

    private static final Identifier MODIFIER = MmsTweaks.id("ghast_sprint");

    private static final double SPRINT_SPEED = 0.15D;

    private static final Map<UUID, Boosted> BOOSTED = new HashMap<>();

    private record Boosted(
        HappyGhast ghast,
        UUID rider
    ) {}

    private GhastBoost() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(
            GhastSprint.TYPE,
            GhastSprint.CODEC
        );
        ServerPlayNetworking.registerGlobalReceiver(
            GhastSprint.TYPE,
            (payload, context) -> receive(
                context.player(),
                payload.sprinting()
            )
        );
        ServerTickEvents.END_SERVER_TICK.register(server -> sweep());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BOOSTED.clear());
    }

    private static void receive(
        ServerPlayer player,
        boolean sprinting
    ) {
        if (!(player.getVehicle() instanceof HappyGhast ghast) || ghast.getControllingPassenger() != player) {
            return;
        }

        if (sprinting) {
            apply(ghast);
            BOOSTED.put(
                ghast.getUUID(),
                new Boosted(
                    ghast,
                    player.getUUID()
                )
            );
        } else {
            release(ghast);
            BOOSTED.remove(ghast.getUUID());
        }
    }

    private static void sweep() {
        Iterator<Boosted> boosted = BOOSTED.values().iterator();
        while (boosted.hasNext()) {
            Boosted entry = boosted.next();
            HappyGhast ghast = entry.ghast();
            boolean ridden = !ghast.isRemoved()
                && ghast.getControllingPassenger() instanceof ServerPlayer rider
                && rider.getUUID().equals(entry.rider());
            if (!ridden) {
                release(ghast);
                boosted.remove();
            }
        }
    }

    private static void apply(HappyGhast ghast) {
        AttributeInstance speed = ghast.getAttribute(Attributes.FLYING_SPEED);
        if (speed == null) {
            return;
        }

        speed.addOrUpdateTransientModifier(new AttributeModifier(
            MODIFIER,
            SPRINT_SPEED - speed.getBaseValue(),
            AttributeModifier.Operation.ADD_VALUE
        ));
    }

    private static void release(HappyGhast ghast) {
        AttributeInstance speed = ghast.getAttribute(Attributes.FLYING_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER);
        }
    }
}
