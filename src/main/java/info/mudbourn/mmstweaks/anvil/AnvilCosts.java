package info.mudbourn.mmstweaks.anvil;

import info.mudbourn.mmstweaks.mixin.anvil.ServerPlayerAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class AnvilCosts {

    private static final ThreadLocal<Integer> REQUIREMENT = ThreadLocal.withInitial(() -> -1);

    private AnvilCosts() {}

    public static void setRequirement(int level) {
        REQUIREMENT.set(level);
    }

    public static void clearRequirement() {
        REQUIREMENT.remove();
    }

    public static void spendLevels(
        Player player,
        int levelCost
    ) {
        int base = Math.max(
            REQUIREMENT.get(),
            0
        );
        int from = Math.max(
            Math.min(
                player.experienceLevel,
                base
            ) - levelCost,
            0
        );
        int points = 0;
        for (int level = from; level < from + levelCost; level++) {
            points += neededAt(level);
        }
        removePoints(
            player,
            points
        );
        clearRequirement();
    }

    private static int neededAt(int level) {
        if (level >= 30) {
            return 112 + (level - 30) * 9;
        }
        return level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    private static void removePoints(
        Player player,
        int points
    ) {
        float progress = player.experienceProgress - (float) points / player.getXpNeededForNextLevel();
        while (progress < 0.0F) {
            float remaining = progress * player.getXpNeededForNextLevel();
            boolean hadLevel = player.experienceLevel > 0;
            player.experienceLevel = Math.max(
                player.experienceLevel - 1,
                0
            );
            progress = hadLevel ? 1.0F + remaining / player.getXpNeededForNextLevel() : 0.0F;
        }
        while (progress >= 1.0F) {
            progress = (progress - 1.0F) * player.getXpNeededForNextLevel();
            player.experienceLevel++;
            progress = progress / player.getXpNeededForNextLevel();
        }
        player.experienceProgress = progress;
        if (player instanceof ServerPlayer serverPlayer) {
            ((ServerPlayerAccessor) serverPlayer).mmsTweaks$setLastSentExp(-1);
        }
    }
}
