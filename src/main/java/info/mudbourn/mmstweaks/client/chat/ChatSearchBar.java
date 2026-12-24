package info.mudbourn.mmstweaks.client.chat;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class ChatSearchBar {

    private static final Identifier ICON = Identifier.withDefaultNamespace("icon/search");
    private static final int ICON_X = 2;
    private static final int ICON_SIZE = 16;
    private static final int ICON_RISE = 35;
    private static final int BOX_X = 22;
    private static final int BOX_RISE = 31;
    private static final int BOX_HEIGHT = 12;
    private static final int PANEL_X = 2;
    private static final int PANEL_WIDTH = 146;
    private static final int PANEL_HEIGHT = 76;
    private static final int PANEL_RISE = 113;
    private static final int BED_RISE = 58;
    private static final int TEXT = -2039584;

    private final ChatScreen screen;
    private final EditBox input;
    private final EditBox box;
    private final List<Button> toggles;
    private boolean panel;
    private boolean changed;

    public ChatSearchBar(
        ChatScreen screen,
        EditBox input,
        EditBox box
    ) {
        this.screen = screen;
        this.input = input;
        this.box = box;
        box.setBordered(false);
        box.setMaxLength(256);
        box.setHint(Component.translatable("mms_tweaks.chat.search"));
        ChatSearch.start();
        box.setValue(ChatSearch.query());
        box.setResponder(ChatSearch::query);
        box.visible = ChatSearch.shown();
        input.setCanLoseFocus(box.visible);
        toggles = List.of(
            toggle(
                "case_sensitive",
                0
            ),
            toggle(
                "regex",
                22
            )
        );
    }

    public static EditBox createBox(
        Font font,
        int screenWidth,
        int screenHeight
    ) {
        return new EditBox(
            font,
            BOX_X,
            screenHeight - BOX_RISE,
            screenWidth / 4,
            BOX_HEIGHT,
            Component.translatable("mms_tweaks.chat.search")
        );
    }

    public boolean typing() {
        return box.visible && screen.getFocused() == box;
    }

    public boolean click(MouseButtonEvent event) {
        if (!panel) {
            return false;
        }
        for (Button toggle : toggles) {
            if (toggle.mouseClicked(
                event,
                false
            )) {
                return true;
            }
        }
        return event.x() >= PANEL_X
            && event.x() < PANEL_X + PANEL_WIDTH
            && event.y() >= screen.height - PANEL_RISE
            && event.y() < screen.height - PANEL_RISE + PANEL_HEIGHT;
    }

    public boolean clickIcon(
        double x,
        double y,
        boolean right
    ) {
        if (!overIcon(
            x,
            y
        )) {
            return false;
        }
        if (right) {
            panel = !panel;
        } else {
            toggle();
        }
        return true;
    }

    public void toggle() {
        if (box.visible) {
            close();
        } else {
            open();
        }
    }

    public void close() {
        ChatSearch.shown(false);
        box.visible = false;
        screen.setFocused(input);
        input.setCanLoseFocus(false);
        ChatSearch.end();
    }

    public void leave() {
        ChatSearch.end();
        if (changed) {
            ChatConfig.save();
        }
    }

    public void extract(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        float partialTick
    ) {
        Minecraft client = Minecraft.getInstance();
        moveBedButton();
        graphics.blitSprite(
            RenderPipelines.GUI_TEXTURED,
            ICON,
            ICON_X,
            screen.height - ICON_RISE,
            ICON_SIZE,
            ICON_SIZE
        );
        if (overIcon(
            mouseX,
            mouseY
        )) {
            graphics.setTooltipForNextFrame(
                client.font,
                client.font.split(
                    Component.translatable("mms_tweaks.chat.search.help"),
                    200
                ),
                mouseX,
                mouseY
            );
        }
        if (box.visible) {
            graphics.fill(
                BOX_X - 2,
                screen.height - BOX_RISE - 2,
                (int) (screen.width * 0.31F),
                screen.height - BOX_RISE + 10,
                client.options.getBackgroundColor(Integer.MIN_VALUE)
            );
            box.setTextColor(switch (ChatSearch.status()) {
                case IDLE -> TEXT;
                case MATCHED -> 0xFF55FF55;
                case NOTHING -> 0xFFFFFF55;
                case INVALID -> 0xFFFF5555;
            });
            box.extractRenderState(
                graphics,
                mouseX,
                mouseY,
                partialTick
            );
            graphics.text(
                client.font,
                ChatSearch.error(),
                BOX_X + 8 + screen.width / 4,
                screen.height - BOX_RISE,
                0xFFAA0000
            );
        }
        if (panel) {
            graphics.fill(
                PANEL_X,
                screen.height - PANEL_RISE,
                PANEL_X + PANEL_WIDTH,
                screen.height - PANEL_RISE + PANEL_HEIGHT,
                0xE0101010
            );
            graphics.outline(
                PANEL_X,
                screen.height - PANEL_RISE,
                PANEL_WIDTH,
                PANEL_HEIGHT,
                0xFF808080
            );
            for (Button toggle : toggles) {
                toggle.extractRenderState(
                    graphics,
                    mouseX,
                    mouseY,
                    partialTick
                );
            }
        }
    }

    private void open() {
        ChatSearch.shown(true);
        box.visible = true;
        input.setCanLoseFocus(true);
        screen.setFocused(box);
        ChatSearch.start();
        box.setValue(ChatSearch.query());
    }

    private boolean overIcon(
        double x,
        double y
    ) {
        return x >= ICON_X
            && x < ICON_X + ICON_SIZE
            && y >= screen.height - ICON_RISE
            && y < screen.height - ICON_RISE + ICON_SIZE;
    }

    private Button toggle(
        String name,
        int offset
    ) {
        Component label = label(name);
        return Button.builder(
                label,
                button -> {
                    ChatConfig.Search config = ChatConfig.get().search;
                    if (name.equals("regex")) {
                        config.regex = !config.regex;
                    } else {
                        config.caseSensitive = !config.caseSensitive;
                    }
                    changed = true;
                    Component next = label(name);
                    button.setMessage(next);
                    button.setWidth(Minecraft.getInstance().font.width(next) + 10);
                    ChatSearch.apply();
                }
            )
            .bounds(
                PANEL_X + 6,
                screen.height - PANEL_RISE + 6 + offset,
                Minecraft.getInstance().font.width(label) + 10,
                20
            )
            .tooltip(Tooltip.create(Component.translatable("mms_tweaks.chat.search." + name + ".tooltip")))
            .build();
    }

    private static Component label(String name) {
        ChatConfig.Search config = ChatConfig.get().search;
        boolean on = name.equals("regex")
            ? config.regex
            : config.caseSensitive;
        return Component.translatable(
            "mms_tweaks.chat.search." + name,
            Component.translatable(on
                ? "options.on"
                : "options.off")
        );
    }

    private void moveBedButton() {
        if (!(screen instanceof InBedChatScreen)) {
            return;
        }
        for (GuiEventListener child : screen.children()) {
            if (child instanceof Button button) {
                button.setY(screen.height - (box.visible
                    ? BED_RISE
                    : 40));
            }
        }
    }
}
