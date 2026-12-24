package info.mudbourn.mmstweaks.client.chat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class ChatShift {

    private ChatShift() {
    }

    public static int offset() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        ChatConfig.Layout config = ChatConfig.get().layout;
        if (!config.dynamicShift
                || player == null
                || client.gameMode == null
                || !client.gameMode.canHurtPlayer()) {
            return config.shift;
        }
        double scale = client.options.chatScale().get();
        int armor = player.getArmorValue();
        int armorRows = armor == 0
            ? 0
            : 1 + (armor - 1) / 20;
        int rows = (int) (player.getMaxHealth() + player.getAbsorptionAmount() - 1) / 20;
        double healthScale = rows > 7
            ? 0.3
            : 0.00583333 * rows * rows * rows - 0.0722619 * rows * rows + 0.154048 * rows + 0.918571;
        return armorRows * Mth.floor(10 / scale)
            + rows * Mth.floor(10 * healthScale / scale)
            + config.shift;
    }
}
