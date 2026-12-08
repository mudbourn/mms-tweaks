package info.mudbourn.mmstweaks.client.credits;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public final class MenuCredits {

    private static final Component TITLE_TEXT = Component.literal("MMS Live Official Modpack 3.1.0");

    private static final Component PAUSE_TEXT = Component.literal("Take 4K screenshots with F9").withStyle(ChatFormatting.DARK_GRAY);

    private static final int MARGIN = 2;

    private static final int TITLE_BOTTOM = 20;

    private static final int PAUSE_BOTTOM = 10;

    private MenuCredits() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterExtract(screen).register((target, graphics, mouseX, mouseY, tickDelta) ->
                    graphics.text(
                        client.font,
                        TITLE_TEXT,
                        target.width - client.font.width(TITLE_TEXT) - MARGIN,
                        target.height - TITLE_BOTTOM,
                        -1
                    )
                );
            } else if (screen instanceof PauseScreen) {
                ScreenEvents.afterExtract(screen).register((target, graphics, mouseX, mouseY, tickDelta) ->
                    graphics.text(
                        client.font,
                        PAUSE_TEXT,
                        target.width - client.font.width(PAUSE_TEXT) - MARGIN,
                        target.height - PAUSE_BOTTOM,
                        -1
                    )
                );
            }
        });
    }
}
