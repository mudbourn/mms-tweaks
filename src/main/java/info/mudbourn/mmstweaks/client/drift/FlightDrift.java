package info.mudbourn.mmstweaks.client.drift;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class FlightDrift {

    private static final float DEAD_ZONE = 1.0E-5F;

    private FlightDrift() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(FlightDrift::tick);
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || !player.getAbilities().flying) {
            return;
        }

        Vec2 move = player.input.getMoveVector();
        if (Math.abs(move.x) > DEAD_ZONE || Math.abs(move.y) > DEAD_ZONE) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(
            0.0,
            motion.y,
            0.0
        );
    }
}
