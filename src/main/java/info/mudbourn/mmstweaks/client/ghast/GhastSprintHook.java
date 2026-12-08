package info.mudbourn.mmstweaks.client.ghast;

import info.mudbourn.mmstweaks.ghast.GhastSprint;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;

public final class GhastSprintHook {

    private static boolean sent;

    private GhastSprintHook() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(GhastSprintHook::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> sent = false);
    }

    private static void tick(Minecraft minecraft) {
        boolean sprinting = minecraft.player != null
            && minecraft.player.getVehicle() instanceof HappyGhast ghast
            && ghast.getControllingPassenger() == minecraft.player
            && minecraft.options.keySprint.isDown();
        if (sprinting == sent) {
            return;
        }

        sent = sprinting;
        if (minecraft.player != null && ClientPlayNetworking.canSend(GhastSprint.TYPE)) {
            ClientPlayNetworking.send(new GhastSprint(sprinting));
        }
    }
}
