package info.mudbourn.mmstweaks.playerlist;

import com.mojang.serialization.Codec;
import info.mudbourn.mmstweaks.MmsTweaks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class TabList {

    private static final AttachmentType<String> STYLE = AttachmentRegistry.create(
        MmsTweaks.id("player_list_style"),
        builder -> builder
            .persistent(Codec.STRING)
            .copyOnDeath()
    );

    private TabList() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> PlayerListConfig.load());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(
            server,
            handler.getPlayer()
        ));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (server.getTickCount() % period(style(player)) == 0) {
                    send(
                        server,
                        player
                    );
                }
            }
        });
    }

    static void choose(
        ServerPlayer player,
        String id
    ) {
        player.setAttached(
            STYLE,
            id
        );
        send(
            player.level().getServer(),
            player
        );
    }

    static void send(
        MinecraftServer server,
        ServerPlayer player
    ) {
        PlayerListStyle style = style(player);
        int step = server.getTickCount() / period(style);
        PlayerListText text = new PlayerListText(
            server,
            player,
            step
        );
        player.connection.send(new ClientboundTabListPacket(
            text.parse(style.header.at(step)),
            text.parse(style.footer.at(step))
        ));
    }

    private static PlayerListStyle style(ServerPlayer player) {
        return PlayerListConfig.get().style(player.getAttached(STYLE));
    }

    private static int period(PlayerListStyle style) {
        return Math.max(
            style.updateTicks,
            1
        );
    }
}
