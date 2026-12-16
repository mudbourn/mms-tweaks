package info.mudbourn.mmstweaks.ghast;

import info.mudbourn.mmstweaks.MmsTweaks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

public final class GhastBoost {

    private static final Identifier MODIFIER = MmsTweaks.id("ghast_ridden");

    private static final double CRUISE_SPEED = 0.11886D;

    private static final double SPRINT_SPEED = 0.17429D;

    private static final double VANILLA_BASE = 0.05D;

    private static final double DATAPACK_BASE = 0.15D;

    private GhastBoost() {}

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> restoreBase(entity));
    }

    public static void update(HappyGhast ghast) {
        AttributeInstance speed = ghast.getAttribute(Attributes.FLYING_SPEED);
        if (speed == null) {
            return;
        }

        if (!(ghast.getControllingPassenger() instanceof ServerPlayer rider)) {
            speed.removeModifier(MODIFIER);
            return;
        }

        double target = rider.getLastClientInput().sprint() ? SPRINT_SPEED : CRUISE_SPEED;
        double amount = target - speed.getBaseValue();
        AttributeModifier current = speed.getModifier(MODIFIER);
        if (current != null && current.amount() == amount) {
            return;
        }

        speed.addOrUpdateTransientModifier(new AttributeModifier(
            MODIFIER,
            amount,
            AttributeModifier.Operation.ADD_VALUE
        ));
    }

    private static void restoreBase(Entity entity) {
        if (!(entity instanceof HappyGhast ghast)) {
            return;
        }

        AttributeInstance speed = ghast.getAttribute(Attributes.FLYING_SPEED);
        if (speed != null && speed.getBaseValue() == DATAPACK_BASE) {
            speed.setBaseValue(VANILLA_BASE);
        }
    }
}
