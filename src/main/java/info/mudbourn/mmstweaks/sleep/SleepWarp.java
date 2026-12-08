package info.mudbourn.mmstweaks.sleep;

import info.mudbourn.mmstweaks.mixin.sleep.ServerLevelInvoker;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;

public final class SleepWarp {

    private static final int MAX_TICKS = 40;

    private static final double PLAYER_MULTIPLIER = 0.6D;

    private SleepWarp() {}

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(SleepWarp::tick);
    }

    private static void tick(ServerLevel level) {
        if (!level.canSleepThroughNights()) {
            return;
        }

        List<ServerPlayer> players = level.players();
        int total = players.size();
        int sleeping = (int) players.stream().filter(Player::isSleepingLongEnough).count();
        if (sleeping == 0) {
            return;
        }

        Optional<Holder<WorldClock>> clock = level.dimensionType().defaultClock();
        Optional<Holder.Reference<Timeline>> dayLookup = level.registryAccess().get(Timelines.OVERWORLD_DAY);
        if (clock.isEmpty() || dayLookup.isEmpty()) {
            return;
        }

        Timeline day = dayLookup.get().value();
        int dayLength = day.periodTicks().orElse(0);
        if (dayLength <= 0) {
            return;
        }

        long timeOfDay = level.getDefaultClockTime() % dayLength;
        long untilDawn = dayLength - timeOfDay;
        int ticks = (int) Math.min(
            untilDawn,
            warpTicks(
                sleeping,
                total
            )
        );
        boolean reachesDawn = ticks >= untilDawn;
        ServerClockManager clocks = level.clockManager();

        clocks.addTicks(
            clock.get(),
            ticks
        );

        warp(
            level,
            ticks
        );

        if (reachesDawn) {
            if (level.isRaining()) {
                level.resetWeatherCycle();
            }

            ((ServerLevelInvoker) level).mmsTweaks$wakeUpAllPlayers();

            announce(
                players,
                Component.literal("Day " + day.getPeriodCount(clocks)).withStyle(ChatFormatting.GOLD)
            );
            return;
        }

        long remaining = level.isThundering() ? level.getWeatherData().getThunderTime() : untilDawn - ticks;
        if (remaining <= 0) {
            return;
        }

        long seconds = Math.round((double) remaining / Math.max(
            ticks,
            1
        ) / 20.0D);
        String target = level.isThundering() ? "the thunderstorm passes" : "dawn";
        Component status = Component.literal(seconds + "s until " + target + ".");
        if (total > 1) {
            status = Component.literal(sleeping + (sleeping == 1 ? " player sleeping. " : " players sleeping. "))
                .withStyle(sleeping >= total * (1.0D - PLAYER_MULTIPLIER) ? ChatFormatting.DARK_GREEN : ChatFormatting.RED)
                .append(status.copy().withStyle(ChatFormatting.WHITE));
        }

        announce(
            players,
            status
        );
    }

    private static int warpTicks(
        int sleeping,
        int total
    ) {
        if (total == 1) {
            return MAX_TICKS;
        }

        double ratio = (double) sleeping / total;
        double scaled = ratio * PLAYER_MULTIPLIER;
        double factor = scaled / (scaled * 2.0D - PLAYER_MULTIPLIER - ratio + 1.0D);

        return (int) Math.round(MAX_TICKS * factor);
    }

    private static void warp(
        ServerLevel level,
        int ticks
    ) {
        ChunkMap chunkMap = level.getChunkSource().chunkMap;
        List<LevelChunk> chunks = new ArrayList<>();
        chunkMap.forEachReadyToSendChunk(chunk -> {
            if (chunkMap.anyPlayerCloseEnoughForSpawning(chunk.getPos())) {
                chunks.add(chunk);
            }
        });
        int speed = level.getGameRules().get(GameRules.RANDOM_TICK_SPEED);

        for (int tick = 0; tick < ticks; tick++) {
            ((ServerLevelInvoker) level).mmsTweaks$advanceWeatherCycle();

            level.updateSkyBrightness();

            for (LevelChunk chunk : chunks) {
                level.tickChunk(
                    chunk,
                    speed
                );

                level.tickThunder(chunk);
            }
        }
    }

    private static void announce(
        List<ServerPlayer> players,
        Component message
    ) {
        for (ServerPlayer player : players) {
            player.sendOverlayMessage(message);
        }
    }
}
