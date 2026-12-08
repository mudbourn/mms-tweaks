package info.mudbourn.mmstweaks.client.language;

import info.mudbourn.mmstweaks.mixin.language.ClientChunkCacheAccessor;
import info.mudbourn.mmstweaks.mixin.language.ChunkStorageAccessor;
import info.mudbourn.mmstweaks.mixin.language.SignTextAccessor;
import info.mudbourn.mmstweaks.mixin.language.TextDisplayAccessor;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.chunk.LevelChunk;

public final class LanguageSwap {

    private LanguageSwap() {}

    public static void reloadLanguages() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getLanguageManager().onResourceManagerReload(minecraft.getResourceManager());
        minecraft.updateTitle();
        minecraft.gui.hud.getChat().rescaleChat();
        if (minecraft.level != null) {
            clearLevelText(minecraft.level);
        }
    }

    private static void clearLevelText(ClientLevel level) {
        Object storage = ((ClientChunkCacheAccessor) level.getChunkSource()).mmsTweaks$storage();
        AtomicReferenceArray<LevelChunk> chunks = ((ChunkStorageAccessor) storage).mmsTweaks$chunks();
        for (int i = 0; i < chunks.length(); i++) {
            LevelChunk chunk = chunks.get(i);
            if (chunk == null) {
                continue;
            }

            for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                if (blockEntity instanceof SignBlockEntity sign) {
                    ((SignTextAccessor) sign.getText(SignTextSlot.FRONT)).mmsTweaks$renderMessages(null);
                    ((SignTextAccessor) sign.getText(SignTextSlot.BACK)).mmsTweaks$renderMessages(null);
                }
            }
        }

        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Display.TextDisplay textDisplay) {
                ((TextDisplayAccessor) textDisplay).mmsTweaks$clientDisplayCache(null);
            }
        }
    }
}
