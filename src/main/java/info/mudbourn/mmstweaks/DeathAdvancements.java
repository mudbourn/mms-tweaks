package info.mudbourn.mmstweaks;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

public enum DeathAdvancements {
    DEATH_1,
    DEATH_10,
    DEATH_50,
    DEATH_100,
    BLED_OUT,
    SELF_REVIVE,
    SURVIVE_DOWNED,
    REVIVE_TEAMMATE,
    FUNNY_NUMBER,
    UNFUNNY_NUMBER;

    private final Identifier id = Identifier.fromNamespaceAndPath(
        "mms_gameplay",
        "combat/" + name().toLowerCase(Locale.ROOT)
    );

    public void grant(ServerPlayer player) {
        AdvancementHolder advancement = player.level().getServer().getAdvancements().get(this.id);

        if (advancement == null) return;

        PlayerAdvancements advancements = player.getAdvancements();

        for (String criterion : advancements.getOrStartProgress(advancement).getRemainingCriteria()) {
            advancements.award(
                advancement,
                criterion
            );
        }
    }
}
