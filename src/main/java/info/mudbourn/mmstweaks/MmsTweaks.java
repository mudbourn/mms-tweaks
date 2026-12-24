package info.mudbourn.mmstweaks;

import info.mudbourn.mmstweaks.chat.UnsignedChat;
import info.mudbourn.mmstweaks.command.MmsCommands;
import info.mudbourn.mmstweaks.command.TestingCommands;
import info.mudbourn.mmstweaks.log.LogSilencer;
import info.mudbourn.mmstweaks.loops.DatapackLoops;
import info.mudbourn.mmstweaks.net.ChatReportsOff;
import info.mudbourn.mmstweaks.net.DownedStatus;
import info.mudbourn.mmstweaks.net.RoundsQuipSeen;
import info.mudbourn.mmstweaks.net.SelfReviveRequest;
import info.mudbourn.mmstweaks.playerlist.PlayerListCommands;
import info.mudbourn.mmstweaks.playerlist.TabList;
import info.mudbourn.mmstweaks.revive.DeathMilestones;
import info.mudbourn.mmstweaks.revive.Downed;
import info.mudbourn.mmstweaks.revive.NightsSurvived;
import info.mudbourn.mmstweaks.revive.SelfRevives;
import info.mudbourn.mmstweaks.sleep.SleepWarp;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public class MmsTweaks implements ModInitializer {

    public static final String MOD_ID = "mms_tweaks";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(
            server -> LogSilencer.summary("World ready")
        );
        PayloadTypeRegistry.serverboundPlay().register(
            SelfReviveRequest.TYPE,
            SelfReviveRequest.CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
            RoundsQuipSeen.TYPE,
            RoundsQuipSeen.CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
            DownedStatus.TYPE,
            DownedStatus.CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
            ChatReportsOff.TYPE,
            ChatReportsOff.CODEC
        );
        UnsignedChat.register();
        SleepWarp.register();
        SelfRevives.register();
        NightsSurvived.register();
        DeathMilestones.register();
        DatapackLoops.register();
        TestingCommands.register();
        MmsCommands.register();
        TabList.register();
        PlayerListCommands.register();
        if (FabricLoader.getInstance().isModLoaded("absolutrevive")) {
            ServerPlayNetworking.registerGlobalReceiver(
                SelfReviveRequest.TYPE,
                (payload, context) -> Downed.selfRevive(context.player())
            );
        }
    }
}
