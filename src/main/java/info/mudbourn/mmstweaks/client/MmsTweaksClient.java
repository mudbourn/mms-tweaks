package info.mudbourn.mmstweaks.client;

import info.mudbourn.mmstweaks.client.camera.CameraGlue;
import info.mudbourn.mmstweaks.client.credits.MenuCredits;
import info.mudbourn.mmstweaks.client.drift.FlightDrift;
import info.mudbourn.mmstweaks.client.ghast.GhastSprintHook;
import info.mudbourn.mmstweaks.client.revive.SelfReviveHold;
import info.mudbourn.mmstweaks.client.slain.JingleCommand;
import info.mudbourn.mmstweaks.client.slain.SlainFlow;
import info.mudbourn.mmstweaks.log.LogSilencer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

public class MmsTweaksClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientLifecycleEvents.CLIENT_STARTED.register(
            client -> LogSilencer.summary("Game started")
        );
        FabricLoader loader = FabricLoader.getInstance();
        SlainFlow.register();
        JingleCommand.register();
        WaterDebug.register();
        MenuCredits.register();
        GhastSprintHook.register();
        FlightDrift.register();
        if (loader.isModLoaded("absolutrevive")) {
            SelfReviveHold.register();
        }
        if (loader.isModLoaded("leawind_third_person")
                && loader.isModLoaded("perspective_api")
                && loader.isModLoaded("cinematic_respawn")) {
            CameraGlue.register();
        }
    }
}
