package info.mudbourn.mmstweaks.chat;

import info.mudbourn.mmstweaks.net.ChatReportsOff;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.arguments.ArgumentSignatures;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;

import java.util.Optional;

public final class UnsignedChat {

    private UnsignedChat() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (server.isDedicatedServer() && ServerPlayNetworking.canSend(
                handler,
                ChatReportsOff.TYPE
            )) {
                sender.sendPacket(new ChatReportsOff());
            }
        });
    }

    public static Packet<?> system(Packet<?> packet) {
        if (!(packet instanceof ClientboundPlayerChatPacket chat)) {
            return packet;
        }
        Component content = chat.unsignedContent().orElseGet(() -> Component.literal(chat.body().content()));
        return new ClientboundSystemChatPacket(
            chat.chatType().decorate(content),
            false
        );
    }

    public static ServerboundChatPacket strip(ServerboundChatPacket packet) {
        return new ServerboundChatPacket(
            packet.message(),
            packet.timeStamp(),
            packet.salt(),
            Optional.empty(),
            packet.lastSeenMessages()
        );
    }

    public static ServerboundChatCommandSignedPacket strip(ServerboundChatCommandSignedPacket packet) {
        return new ServerboundChatCommandSignedPacket(
            packet.command(),
            packet.timeStamp(),
            packet.salt(),
            ArgumentSignatures.EMPTY,
            packet.lastSeenMessages()
        );
    }
}
