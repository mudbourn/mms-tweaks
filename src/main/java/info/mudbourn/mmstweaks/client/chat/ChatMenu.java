package info.mudbourn.mmstweaks.client.chat;

import com.mojang.blaze3d.platform.InputConstants;
import info.mudbourn.mmstweaks.mixin.chat.ChatComponentAccessor;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

public final class ChatMenu {

    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId(2000L);
    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_FOCUSED = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final SoundEvent SIZZLE = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(
        "mms_tweaks",
        "chat.delete"
    ));
    private static final Pattern URL = Pattern.compile(
        "(?:https?://|www)[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]"
    );
    private static final int HEIGHT = 18;
    private static final int PADDING = 4;
    private static final int ICON = 16;
    private static final int SMALLEST_SUB = 24;
    private static final int SIZZLE_TICKS = 5;

    private final ChatScreen screen;
    private final Consumer<String> reply;
    private final List<Group> groups = new ArrayList<>();
    private @Nullable GuiMessage target;
    private int x;
    private int y;
    private int mainWidth;
    private int focusedGroup = -1;
    private int focusedSub = -1;
    private int lastMouseX;
    private int lastMouseY;
    private boolean swallowSpace;

    private record Sub(
        Component label,
        @Nullable Component tooltip,
        Runnable action
    ) {
    }

    private record Group(
        Component label,
        @Nullable ItemStack item,
        @Nullable ResolvableProfile face,
        List<Sub> subs,
        Runnable action
    ) {
    }

    private record Sender(
        UUID id,
        String name
    ) {
    }

    public ChatMenu(
        ChatScreen screen,
        Consumer<String> reply
    ) {
        this.screen = screen;
        this.reply = reply;
    }

    public boolean isOpen() {
        return target != null;
    }

    public void close() {
        target = null;
        focusedGroup = -1;
        focusedSub = -1;
        groups.clear();
    }

    public boolean open(
        double mouseX,
        double mouseY
    ) {
        if (!ChatConfig.get().menu.contextMenu) {
            return false;
        }
        GuiMessage message = messageAt(
            mouseX,
            mouseY
        );
        if (message == null) {
            return false;
        }
        close();
        target = message;
        fill(message);
        Font font = Minecraft.getInstance().font;
        mainWidth = groups.stream()
            .mapToInt(group -> font.width(group.label()) + PADDING * 2 + ICON + 2)
            .max()
            .orElse(0);
        int width = mainWidth;
        int height = groups.size() * HEIGHT;
        for (int i = 0; i < groups.size(); i++) {
            width = Math.max(
                width,
                mainWidth + subWidth(groups.get(i))
            );
            height = Math.max(
                height,
                (i + groups.get(i).subs().size()) * HEIGHT
            );
        }
        x = (int) mouseX;
        y = (int) mouseY;
        if (x + width > screen.width) {
            x = Math.max(
                screen.width - width - 4,
                0
            );
        }
        if (y + height > screen.height) {
            y = Math.max(
                screen.height - height - 4,
                0
            );
        }
        lastMouseX = (int) mouseX;
        lastMouseY = (int) mouseY;
        return true;
    }

    public boolean covers(
        double mouseX,
        double mouseY
    ) {
        return target != null && (groupAt(
            mouseX,
            mouseY
        ) >= 0 || subAt(
            mouseX,
            mouseY
        ) >= 0);
    }

    public boolean click(MouseButtonEvent event) {
        if (target == null) {
            return false;
        }
        int sub = subAt(
            event.x(),
            event.y()
        );
        int group = groupAt(
            event.x(),
            event.y()
        );
        if (sub >= 0) {
            run(groups.get(focusedGroup).subs().get(sub).action());
            return true;
        }
        if (group >= 0) {
            run(groups.get(group).action());
            return true;
        }
        close();
        return event.button() != InputConstants.MOUSE_BUTTON_RIGHT;
    }

    public boolean key(KeyEvent event) {
        swallowSpace = false;
        if (target == null) {
            return false;
        }
        if (event.isEscape()) {
            close();
        } else if (event.isCycleFocus()) {
            step(event.hasShiftDown()
                ? -1
                : 1);
        } else if (event.isUp() || event.isDown()) {
            move(event.isUp()
                ? -1
                : 1);
        } else if (event.isRight() && focusedGroup >= 0 && !groups.get(focusedGroup).subs().isEmpty()) {
            focusedSub = Math.max(
                focusedSub,
                0
            );
        } else if (event.isLeft()) {
            focusedSub = -1;
        } else if (event.isSelection() && focusedGroup >= 0) {
            swallowSpace = event.input() == InputConstants.KEY_SPACE;
            Group group = groups.get(focusedGroup);
            run(focusedSub < 0
                ? group.action()
                : group.subs().get(focusedSub).action());
        } else {
            return false;
        }
        return true;
    }

    public boolean swallow(int codepoint) {
        boolean swallow = swallowSpace && codepoint == ' ';
        swallowSpace = false;
        return swallow;
    }

    public void extract(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY
    ) {
        if (target == null) {
            return;
        }
        if (ChatPipeline.chat().mmsTweaks$all().stream().noneMatch(message -> message == target)) {
            close();
            return;
        }
        hover(
            mouseX,
            mouseY
        );
        graphics.nextStratum();
        outline(graphics);
        graphics.nextStratum();
        for (int i = 0; i < groups.size(); i++) {
            Group group = groups.get(i);
            int rowY = y + i * HEIGHT;
            button(
                graphics,
                x,
                rowY,
                mainWidth,
                i == focusedGroup && focusedSub < 0
            );
            if (group.item() != null) {
                graphics.item(
                    group.item(),
                    x + 1,
                    rowY + 1
                );
            }
            if (group.face() != null) {
                PlayerFaceExtractor.extractRenderState(
                    graphics,
                    group.face(),
                    x + 3,
                    rowY + 3,
                    12
                );
            }
            graphics.text(
                Minecraft.getInstance().font,
                group.label(),
                x + PADDING + ICON + 2,
                rowY + 5,
                0xFFFFFFFF
            );
        }
        if (focusedGroup >= 0) {
            subs(
                graphics,
                mouseX,
                mouseY
            );
        }
    }

    private void subs(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY
    ) {
        Group group = groups.get(focusedGroup);
        Font font = Minecraft.getInstance().font;
        int width = subWidth(group);
        for (int i = 0; i < group.subs().size(); i++) {
            Sub sub = group.subs().get(i);
            int rowY = y + (focusedGroup + i) * HEIGHT;
            button(
                graphics,
                x + mainWidth,
                rowY,
                width,
                i == focusedSub
            );
            graphics.text(
                font,
                sub.label(),
                x + mainWidth + PADDING,
                rowY + 5,
                0xFFFFFFFF
            );
            if (i == focusedSub && sub.tooltip() != null) {
                graphics.setTooltipForNextFrame(
                    font,
                    font.split(
                        sub.tooltip(),
                        Math.max(
                            screen.width / 2,
                            200
                        )
                    ),
                    mouseX,
                    mouseY
                );
            }
        }
    }

    private static void button(
        GuiGraphicsExtractor graphics,
        int left,
        int top,
        int width,
        boolean focused
    ) {
        graphics.blitSprite(
            RenderPipelines.GUI_TEXTURED,
            focused
                ? BUTTON_FOCUSED
                : BUTTON,
            left,
            top,
            width,
            HEIGHT
        );
    }

    private void hover(
        int mouseX,
        int mouseY
    ) {
        if (mouseX == lastMouseX && mouseY == lastMouseY) {
            return;
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        int sub = subAt(
            mouseX,
            mouseY
        );
        int group = groupAt(
            mouseX,
            mouseY
        );
        if (sub >= 0) {
            focusedSub = sub;
        } else if (group >= 0) {
            focusedGroup = group;
            focusedSub = -1;
        }
    }

    private void step(int direction) {
        List<int[]> order = new ArrayList<>();
        int current = -1;
        for (int i = 0; i < groups.size(); i++) {
            for (int j = -1; j < groups.get(i).subs().size(); j++) {
                if (i == focusedGroup && j == focusedSub) {
                    current = order.size();
                }
                order.add(new int[] {
                    i,
                    j
                });
            }
        }
        int next = current < 0 && direction < 0
            ? order.size() - 1
            : Math.floorMod(
                current + direction,
                order.size()
            );
        focusedGroup = order.get(next)[0];
        focusedSub = order.get(next)[1];
    }

    private void move(int direction) {
        if (focusedSub >= 0) {
            focusedSub = Math.floorMod(
                focusedSub + direction,
                groups.get(focusedGroup).subs().size()
            );
        } else if (focusedGroup < 0) {
            focusedGroup = direction > 0
                ? 0
                : groups.size() - 1;
        } else {
            focusedGroup = Math.floorMod(
                focusedGroup + direction,
                groups.size()
            );
        }
    }

    private void run(Runnable action) {
        action.run();
        close();
    }

    private int subWidth(Group group) {
        Font font = Minecraft.getInstance().font;
        return group.subs().isEmpty()
            ? 0
            : Math.max(
                group.subs()
                    .stream()
                    .mapToInt(sub -> font.width(sub.label()) + PADDING * 2)
                    .max()
                    .orElse(0),
                SMALLEST_SUB
            );
    }

    private int groupAt(
        double mouseX,
        double mouseY
    ) {
        if (mouseX < x || mouseX >= x + mainWidth || mouseY < y || mouseY >= y + groups.size() * HEIGHT) {
            return -1;
        }
        return (int) ((mouseY - y) / HEIGHT);
    }

    private int subAt(
        double mouseX,
        double mouseY
    ) {
        if (focusedGroup < 0) {
            return -1;
        }
        Group group = groups.get(focusedGroup);
        int top = y + focusedGroup * HEIGHT;
        if (mouseX < x + mainWidth
                || mouseX >= x + mainWidth + subWidth(group)
                || mouseY < top
                || mouseY >= top + group.subs().size() * HEIGHT) {
            return -1;
        }
        return (int) ((mouseY - top) / HEIGHT);
    }

    // Entries //
        private void fill(GuiMessage message) {
            ChatLine line = ChatLineHolder.of(message);
            Component whole = ChatHeads.without(line == null
                ? message.content()
                : line.plain());
            Component content = ChatHeads.without(line == null
                ? message.content()
                : line.content());
            addCopyText(
                line,
                whole,
                content
            );
            if (line != null && !line.timestamp().getString().isEmpty()) {
                addTime(line.timestamp());
            }
            if (line != null && line.count() > 1) {
                addCounter(line);
            }
            addLinks(content);
            sender(content).ifPresent(this::addSender);
            addDelete(message);
        }

        private void addCopyText(
            @Nullable ChatLine line,
            Component whole,
            Component content
        ) {
            List<Sub> subs = new ArrayList<>();
            subs.add(copy(
                "raw",
                ChatFormatting.stripFormatting(whole.getString())
            ));
            String formatted = ChatText.formatted(
                whole,
                code -> code
            );
            subs.add(new Sub(
                label("formatted"),
                Component.literal(ChatText.formatted(
                    whole,
                    code -> "\u00a7b" + code + "\u00a7r"
                )),
                () -> toClipboard(formatted)
            ));
            if (line != null) {
                List<Component> parts = line.plain().getSiblings();
                if (!line.timestamp().getString().isEmpty()) {
                    subs.add(copy(
                        "timestampless",
                        join(parts.subList(
                            1,
                            parts.size()
                        ))
                    ));
                }
                if (line.count() > 1) {
                    subs.add(copy(
                        "counterless",
                        join(parts.subList(
                            0,
                            2
                        ))
                    ));
                }
            }
            subs.add(copy(
                "json",
                line == null
                    ? ChatLog.encode(content).toString()
                    : line.encoded().toString()
            ));
            add(
                "text",
                Items.OAK_SIGN,
                subs
            );
        }

        private void addTime(Component timestamp) {
            List<Sub> subs = new ArrayList<>();
            subs.add(copy(
                "time_text",
                ChatFormatting.stripFormatting(timestamp.getString()).strip()
            ));
            if (timestamp.getStyle().getHoverEvent() instanceof HoverEvent.ShowText shown) {
                subs.add(copy(
                    "hover_text",
                    ChatFormatting.stripFormatting(shown.value().getString())
                ));
            }
            String millis = timestamp.getStyle().getInsertion();
            if (millis != null && millis.matches("\\d{1,18}")) {
                subs.add(copy(
                    "time_formatted",
                    ChatPipeline.format(
                        ChatConfig.get().menu.timeFormat,
                        "HH:mm:ss MM/dd/yyyy",
                        Instant.ofEpochMilli(Long.parseLong(millis)).atZone(ZoneId.systemDefault())
                    )
                ));
                subs.add(copy(
                    "unix",
                    millis
                ));
            }
            add(
                "time",
                Items.CLOCK,
                subs
            );
        }

        private void addCounter(ChatLine line) {
            add(
                "counter",
                Items.MAP,
                List.of(
                    copy(
                        "counter_text",
                        ChatFormatting.stripFormatting(line.plain().getSiblings().get(2).getString()).strip()
                    ),
                    copy(
                        "counter_value",
                        Integer.toString(line.count())
                    )
                )
            );
        }

        private void addLinks(Component content) {
            Set<String> files = new LinkedHashSet<>();
            Set<String> web = new LinkedHashSet<>();
            content.visit(
                (style, text) -> {
                    if (style.getClickEvent() instanceof ClickEvent.OpenFile file) {
                        files.add(file.path());
                    } else if (style.getClickEvent() instanceof ClickEvent.OpenUrl open) {
                        web.add(open.uri().toString());
                    }
                    return Optional.empty();
                },
                Style.EMPTY
            );
            Matcher matcher = URL.matcher(ChatFormatting.stripFormatting(content.getString()));
            while (matcher.find()) {
                web.add(matcher.group());
            }
            List<Sub> subs = new ArrayList<>();
            files.forEach(file -> subs.add(link(
                file,
                subs.size() + 1,
                ChatFormatting.GOLD
            )));
            web.forEach(url -> subs.add(link(
                url,
                subs.size() + 1,
                ChatFormatting.BLUE
            )));
            if (!subs.isEmpty()) {
                add(
                    "links",
                    Items.IRON_CHAIN,
                    subs
                );
            }
        }

        private void addSender(Sender sender) {
            add(
                "sender",
                Items.NAME_TAG,
                List.of(
                    copy(
                        "name",
                        sender.name()
                    ),
                    copy(
                        "uuid",
                        sender.id().toString()
                    )
                )
            );
            PlayerInfo info = Minecraft.getInstance().getConnection() == null
                ? null
                : Minecraft.getInstance().getConnection().getPlayerInfo(sender.id());
            groups.add(new Group(
                label("reply"),
                null,
                info == null
                    ? ResolvableProfile.createUnresolved(sender.id())
                    : ResolvableProfile.createResolved(info.getProfile()),
                List.of(),
                () -> reply.accept(ChatConfig.get().menu.replyFormat.replace(
                    "$",
                    sender.name()
                ))
            ));
        }

        private void addDelete(GuiMessage message) {
            groups.add(new Group(
                label("delete"),
                new ItemStack(Items.BARRIER),
                null,
                List.of(),
                () -> delete(message)
            ));
        }

        private void add(
            String name,
            Item item,
            List<Sub> subs
        ) {
            groups.add(new Group(
                label(name),
                new ItemStack(item),
                null,
                subs,
                subs.getFirst().action()
            ));
        }

        private Sub link(
            String link,
            int number,
            ChatFormatting color
        ) {
            return new Sub(
                Component.translatable(
                    "mms_tweaks.chat.menu.link",
                    number
                ),
                Component.literal(link).withStyle(
                    color,
                    ChatFormatting.UNDERLINE
                ),
                () -> toClipboard(link)
            );
        }

        private Sub copy(
            String name,
            String text
        ) {
            return new Sub(
                label(name),
                Component.literal(text),
                () -> toClipboard(text)
            );
        }
    // END Entries //

    private static MutableComponent label(String name) {
        return Component.translatable("mms_tweaks.chat.menu." + name);
    }

    private static String join(List<Component> parts) {
        StringBuilder text = new StringBuilder();
        parts.forEach(part -> text.append(ChatHeads.without(part).getString()));
        return ChatFormatting.stripFormatting(text.toString()).strip();
    }

    private static void toClipboard(String text) {
        Minecraft client = Minecraft.getInstance();
        client.keyboardHandler.setClipboard(text);
        SystemToast.addOrUpdate(
            client.gui.toastManager(),
            TOAST,
            Component.translatable("mms_tweaks.chat.copied").withStyle(ChatFormatting.GREEN),
            Component.literal(client.font.plainSubstrByWidth(
                text,
                140
            ))
        );
    }

    private void delete(GuiMessage message) {
        ChatConfig.Menu config = ChatConfig.get().menu;
        if (!config.deletionWarning) {
            erase(message);
            return;
        }
        Minecraft client = Minecraft.getInstance();
        ChatComponentAccessor chat = ChatPipeline.chat();
        client.gui.setScreen(new DeletionWarningScreen(
            screen,
            message.content(),
            chat.mmsTweaks$scroll(),
            () -> erase(message)
        ));
    }

    private static void erase(GuiMessage message) {
        ChatPipeline.remove(message);
        if (ChatConfig.get().menu.deletionSizzle) {
            Minecraft.getInstance().getSoundManager().playDelayed(
                SimpleSoundInstance.forUI(
                    SIZZLE,
                    1.0F
                ),
                SIZZLE_TICKS
            );
        }
    }

    private static Optional<Sender> sender(Component content) {
        Optional<Sender> shown = content.visit(
            (style, text) -> {
                if (!(style.getHoverEvent() instanceof HoverEvent.ShowEntity hover)
                        || hover.entity().type != EntityTypes.PLAYER) {
                    return Optional.empty();
                }
                return Optional.of(new Sender(
                    hover.entity().uuid,
                    name(
                        hover.entity().uuid,
                        hover.entity().name.map(Component::getString).orElse(null)
                    )
                ));
            },
            Style.EMPTY
        );
        UUID chat = ChatSender.of(content);
        if (shown.isPresent() || chat == null) {
            return shown;
        }
        return Optional.of(new Sender(
            chat,
            name(
                chat,
                null
            )
        ));
    }

    private static String name(
        UUID id,
        @Nullable String fallback
    ) {
        PlayerInfo info = Minecraft.getInstance().getConnection() == null
            ? null
            : Minecraft.getInstance().getConnection().getPlayerInfo(id);
        return info != null
            ? info.getProfile().name()
            : Objects.requireNonNullElse(
                fallback,
                id.toString()
            );
    }

    private static int chatBottom() {
        Minecraft client = Minecraft.getInstance();
        int height = client.getWindow().getGuiScaledHeight() - 40;
        return Mth.floor(height / client.options.chatScale().get().floatValue()) - ChatShift.offset();
    }

    private static int entryHeight() {
        return (int) (9.0 * (Minecraft.getInstance().options.chatLineSpacing().get() + 1.0));
    }

    private static int maxWidth() {
        float scale = Minecraft.getInstance().options.chatScale().get().floatValue();
        return Mth.ceil(ChatPipeline.pixelWidth() / scale) + ChatHeads.lineOffset();
    }

    private static @Nullable GuiMessage messageAt(
        double mouseX,
        double mouseY
    ) {
        Minecraft client = Minecraft.getInstance();
        float scale = client.options.chatScale().get().floatValue();
        double localX = mouseX / scale - 4.0;
        double localY = mouseY / scale;
        int bottom = chatBottom();
        if (localX < -4.0 || localX > maxWidth() + 8 || localY >= bottom) {
            return null;
        }
        ChatComponentAccessor chat = ChatPipeline.chat();
        int row = (int) ((bottom - localY) / entryHeight());
        int index = row + chat.mmsTweaks$scroll();
        if (row >= client.gui.hud.getChat().getLinesPerPage() || index >= chat.mmsTweaks$trimmed().size()) {
            return null;
        }
        return chat.mmsTweaks$trimmed().get(index).parent();
    }

    private void outline(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        ChatComponentAccessor chat = ChatPipeline.chat();
        List<GuiMessage.Line> lines = chat.mmsTweaks$trimmed();
        int first = -1;
        int last = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).parent() == target) {
                first = first < 0
                    ? i
                    : first;
                last = i;
            }
        }
        if (first < 0) {
            return;
        }
        float scale = client.options.chatScale().get().floatValue();
        int bottom = chatBottom();
        int scroll = chat.mmsTweaks$scroll();
        int top = bottom - (last - scroll + 1) * entryHeight();
        int width = maxWidth() + 8;
        graphics.pose().pushMatrix();
        graphics.pose().scale(
            scale,
            scale
        );
        graphics.enableScissor(
            0,
            bottom - client.gui.hud.getChat().getLinesPerPage() * entryHeight(),
            width,
            bottom
        );
        graphics.outline(
            0,
            top,
            width,
            bottom - (first - scroll) * entryHeight() - top,
            0xFF000000 | ChatConfig.color(
                ChatConfig.get().menu.outlineColor,
                0x55FFFF
            )
        );
        graphics.disableScissor();
        graphics.pose().popMatrix();
    }
}
