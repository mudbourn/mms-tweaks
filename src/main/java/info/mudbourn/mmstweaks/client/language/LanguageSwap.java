package info.mudbourn.mmstweaks.client.language;

import info.mudbourn.mmstweaks.mixin.language.SignTextAccessor;
import info.mudbourn.mmstweaks.mixin.language.TextDisplayAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class LanguageSwap {

    private LanguageSwap() {}

    public static void reloadLanguages() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
        minecraft.updateTitle();
        minecraft.gui.hud.getChat().rescaleChat();
        if (minecraft.level != null) {
            clearLevelText(
                minecraft,
                minecraft.level
            );
        }
    }

    private static void clearLevelText(
        Minecraft minecraft,
        ClientLevel level
    ) {
        ClientChunkCache cache = level.getChunkSource();
        ChunkPos center = minecraft.player == null
            ? new ChunkPos(
                0,
                0
            )
            : minecraft.player.chunkPosition();
        int radius = minecraft.options.getEffectiveRenderDistance() + 2;
        for (int x = center.x() - radius; x <= center.x() + radius; x++) {
            for (int z = center.z() - radius; z <= center.z() + radius; z++) {
                LevelChunk chunk = cache.getChunk(
                    x,
                    z,
                    ChunkStatus.FULL,
                    false
                );
                if (chunk != null) {
                    clearSigns(chunk);
                }
            }
        }

        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Display.TextDisplay textDisplay) {
                ((TextDisplayAccessor) textDisplay).mmsTweaks$clientDisplayCache(null);
            }
        }
    }

    private static void clearSigns(LevelChunk chunk) {
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            if (blockEntity instanceof SignBlockEntity sign) {
                ((SignTextAccessor) sign.getText(SignTextSlot.FRONT)).mmsTweaks$renderMessages(null);
                ((SignTextAccessor) sign.getText(SignTextSlot.BACK)).mmsTweaks$renderMessages(null);
            }
        }
    }
}
