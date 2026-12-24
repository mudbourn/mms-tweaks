package info.mudbourn.mmstweaks.client.chat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.ObjectContents;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

public final class ChatHeads {

    private static final String MARK = "";
    private static final String TELL = "/tell ";
    private static final String RESETTING = "0123456789abcdefr";
    private static final Pattern PROFILE_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private static boolean rendering;
    private static boolean serverSentUuid;
    private static @Nullable ClientPacketListener session;

    private record Found(
        Component node,
        int index,
        PlayerInfo info
    ) {
    }

    private record Head(
        Component decorated,
        Component sprite
    ) {
    }

    private record Leaf(
        Component node,
        String text
    ) {
    }

    private ChatHeads() {
    }

    public static boolean rendering() {
        return rendering;
    }

    public static void rendering(boolean value) {
        rendering = value;
    }

    public static int width() {
        ChatConfig.Heads config = ChatConfig.get().heads;
        return 8 + config.rightPadding + Math.round(2.0F * config.threeDeeNess);
    }

    public static int lineOffset() {
        ChatConfig.Heads config = ChatConfig.get().heads;
        return config.enabled
                && config.position == ChatConfig.HeadPosition.BEFORE_LINE
                && config.offsetNonPlayerText
            ? width()
            : 0;
    }

    public static Component added(
        Component message,
        @Nullable UUID sender
    ) {
        ChatConfig.Heads config = ChatConfig.get().heads;
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return message;
        }
        if (connection != session) {
            session = connection;
            serverSentUuid = false;
        }
        if (config.detectNameAliases) {
            learnAlias(message);
        }
        if (!config.enabled || hasSprite(message)) {
            return message;
        }
        boolean heuristicOnly = config.senderDetection == ChatConfig.SenderDetection.HEURISTIC_ONLY
            || message.getContents() instanceof TranslatableContents translatable
                && translatable.getKey().equals("showcaseitem.misc.shared_item");
        UUID id = heuristicOnly
            ? null
            : sender;
        PlayerInfo info = id == null
            ? null
            : connection.getPlayerInfo(id);
        if (info != null) {
            serverSentUuid = true;
        }
        Head head = heuristicOnly
            ? null
            : hovered(
                message,
                id
            );
        if (head == null) {
            boolean guess = info != null
                || config.senderDetection != ChatConfig.SenderDetection.UUID_ONLY
                    && !(serverSentUuid && config.smartHeuristics);
            if (!guess) {
                return message;
            }
            head = guessed(
                connection,
                message,
                info
            );
        }
        if (head == null) {
            return message;
        }
        return config.position == ChatConfig.HeadPosition.BEFORE_LINE
            ? prepend(
                head.sprite(),
                message
            )
            : head.decorated();
    }

    public static Component leading(Component plain) {
        List<Component> parts = plain.getSiblings();
        if (ChatConfig.get().heads.position != ChatConfig.HeadPosition.BEFORE_LINE
                || parts.size() < 2
                || !wraps(parts.get(1))) {
            return plain;
        }
        List<Component> wrapped = parts.get(1).getSiblings();
        MutableComponent line = Component.empty()
            .append(wrapped.getFirst())
            .append(parts.getFirst())
            .append(wrapped.get(1));
        parts.stream()
            .skip(2)
            .forEach(line::append);
        return line;
    }

    public static Component without(Component component) {
        List<Component> siblings = component.getSiblings();
        if (wraps(component)) {
            return without(siblings.get(1));
        }
        ComponentContents contents = component.getContents();
        if (contents instanceof TranslatableContents translatable) {
            Object[] args = translatable.getArgs().clone();
            for (int i = 0; i < args.length; i++) {
                if (args[i] instanceof Component argument) {
                    args[i] = without(argument);
                }
            }
            contents = new TranslatableContents(
                translatable.getKey(),
                translatable.getFallback(),
                args
            );
        }
        MutableComponent copy = MutableComponent.create(contents).setStyle(component.getStyle());
        siblings.stream()
            .filter(sibling -> !ours(sibling))
            .forEach(sibling -> copy.append(without(sibling)));
        return copy;
    }

    private static boolean wraps(Component component) {
        return component.getStyle().isEmpty()
            && component.getContents() instanceof PlainTextContents text
            && text.text().isEmpty()
            && component.getSiblings().size() == 2
            && ours(component.getSiblings().getFirst());
    }

    private static boolean ours(Component component) {
        return component.getContents() instanceof ObjectContents object
            && object.contents() instanceof PlayerSprite
            && MARK.equals(component.getStyle().getInsertion());
    }

    private static boolean hasSprite(Component component) {
        if (component.getContents() instanceof ObjectContents object
                && object.contents() instanceof PlayerSprite) {
            return true;
        }
        if (component.getContents() instanceof TranslatableContents translatable) {
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof Component inner && hasSprite(inner)) {
                    return true;
                }
            }
        }
        return component.getSiblings()
            .stream()
            .anyMatch(ChatHeads::hasSprite);
    }

    private static Component prepend(
        Component sprite,
        Component message
    ) {
        return Component.empty()
            .append(sprite)
            .append(message);
    }

    private static Component sprite(
        UUID uuid,
        @Nullable PlayerInfo info,
        boolean struck
    ) {
        PlayerSprite sprite = new PlayerSprite(
            info == null
                ? ResolvableProfile.createUnresolved(uuid)
                : ResolvableProfile.createResolved(info.getProfile()),
            info == null || info.showHat()
        );
        Style style = Style.EMPTY
            .withColor(ChatFormatting.WHITE)
            .withInsertion(MARK);
        return Component.object(sprite).setStyle(struck
            ? style.withStrikethrough(true)
            : style);
    }

    private static @Nullable Head hovered(
        Component message,
        @Nullable UUID sender
    ) {
        Component node = find(
            message,
            candidate -> candidate.getStyle().getHoverEvent() instanceof HoverEvent.ShowEntity shown
                && shown.entity().type == EntityTypes.PLAYER
                && (sender == null || sender.equals(shown.entity().uuid))
        );
        if (node == null) {
            return null;
        }
        UUID uuid = ((HoverEvent.ShowEntity) node.getStyle().getHoverEvent()).entity().uuid;
        Component sprite = sprite(
            uuid,
            Minecraft.getInstance().getConnection().getPlayerInfo(uuid),
            node.getStyle().isStrikethrough()
        );
        return new Head(
            rewrite(
                message,
                node,
                target -> prepend(
                    sprite,
                    target
                )
            ),
            sprite
        );
    }

    private static @Nullable Head guessed(
        ClientPacketListener connection,
        Component original,
        @Nullable PlayerInfo sender
    ) {
        Component message = literalArgs(original);
        Map<String, PlayerInfo> profiles = new LinkedHashMap<>();
        for (PlayerInfo player : sender == null
                ? List.copyOf(connection.getOnlinePlayers())
                : List.of(sender)) {
            String name = ChatFormatting.stripFormatting(player.getProfile().name());
            if (!name.isEmpty() && !name.contains("|slot_")) {
                profiles.put(
                    name,
                    player
                );
            }
        }
        Found found = told(
            message,
            profiles
        );
        if (found == null) {
            found = named(
                message,
                allNames(profiles)
            );
        }
        if (found != null) {
            return insert(
                message,
                found
            );
        }
        if (sender == null) {
            return null;
        }
        Component sprite = sprite(
            sender.getProfile().id(),
            sender,
            original.getStyle().isStrikethrough()
        );
        return new Head(
            prepend(
                sprite,
                original
            ),
            sprite
        );
    }

    private static Head insert(
        Component message,
        Found found
    ) {
        Component node = found.node();
        Component sprite = sprite(
            found.info().getProfile().id(),
            found.info(),
            node.getStyle().isStrikethrough()
        );
        return new Head(
            rewrite(
                message,
                node,
                target -> found.index() == 0
                    ? prepend(
                        sprite,
                        target
                    )
                    : split(
                        target,
                        found.index(),
                        sprite
                    )
            ),
            sprite
        );
    }

    private static Component split(
        Component node,
        int index,
        Component sprite
    ) {
        String text = ((PlainTextContents) node.getContents()).text();
        String left = text.substring(
            0,
            index
        );
        MutableComponent right = Component.literal(codes(left) + text.substring(index));
        node.getSiblings().forEach(right::append);
        return Component.empty()
            .setStyle(node.getStyle())
            .append(left)
            .append(sprite)
            .append(right);
    }

    private static String codes(String text) {
        StringBuilder active = new StringBuilder();
        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) != ChatFormatting.PREFIX_CODE) {
                continue;
            }
            char code = Character.toLowerCase(text.charAt(i + 1));
            if (ChatFormatting.getByCode(code) == null) {
                continue;
            }
            if (RESETTING.indexOf(code) >= 0) {
                active.setLength(0);
            }
            active.append(
                text,
                i,
                i + 2
            );
        }
        return active.toString();
    }

    private static Map<String, PlayerInfo> allNames(Map<String, PlayerInfo> profiles) {
        Map<String, PlayerInfo> names = new LinkedHashMap<>();
        profiles.values().forEach(player -> {
            Component display = player.getTabListDisplayName();
            if (display == null) {
                return;
            }
            String name = ChatFormatting.stripFormatting(display.getString()).strip();
            if (!name.isEmpty()) {
                names.put(
                    name,
                    player
                );
            }
        });
        names.putAll(profiles);
        ChatConfig.get().heads.nameAliases.forEach((alias, profile) -> {
            PlayerInfo player = profiles.get(profile);
            if (player != null && !alias.isEmpty()) {
                names.put(
                    alias,
                    player
                );
            }
        });
        return names;
    }

    private static @Nullable Found told(
        Component node,
        Map<String, PlayerInfo> profiles
    ) {
        if (node.getStyle().getClickEvent() instanceof ClickEvent.SuggestCommand suggest
                && suggest.command().startsWith(TELL)) {
            PlayerInfo player = profiles.get(suggest.command().substring(TELL.length()).strip());
            if (player != null) {
                return new Found(
                    node,
                    0,
                    player
                );
            }
        }
        for (Component child : children(node)) {
            Found found = told(
                child,
                profiles
            );
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static @Nullable Found named(
        Component message,
        Map<String, PlayerInfo> names
    ) {
        List<String> order = names.keySet()
            .stream()
            .sorted(Comparator.comparingInt(String::length).reversed())
            .toList();
        List<Leaf> run = new ArrayList<>();
        Found found = walk(
            message,
            run,
            order,
            names
        );
        return found != null
            ? found
            : scan(
                run,
                order,
                names
            );
    }

    private static @Nullable Found walk(
        Component node,
        List<Leaf> run,
        List<String> order,
        Map<String, PlayerInfo> names
    ) {
        if (node.getContents() instanceof PlainTextContents text) {
            run.add(new Leaf(
                node,
                text.text()
            ));
        } else {
            Found found = scan(
                run,
                order,
                names
            );
            run.clear();
            if (found != null) {
                return found;
            }
        }
        if (node.getContents() instanceof TranslatableContents translatable) {
            for (Component argument : arguments(translatable)) {
                Found found = named(
                    argument,
                    names
                );
                if (found != null) {
                    return found;
                }
            }
        }
        for (Component sibling : node.getSiblings()) {
            Found found = walk(
                sibling,
                run,
                order,
                names
            );
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static @Nullable Found scan(
        List<Leaf> run,
        List<String> order,
        Map<String, PlayerInfo> names
    ) {
        StringBuilder joined = new StringBuilder();
        run.forEach(leaf -> joined.append(leaf.text()));
        String text = joined.toString();
        boolean inside = false;
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) {
            if (text.charAt(i) == ChatFormatting.PREFIX_CODE && i + 1 < text.length()) {
                inside = false;
                i++;
                continue;
            }
            boolean word = word(text.codePointAt(i));
            if (!inside || !word) {
                for (String name : order) {
                    int end = i + name.length();
                    if (text.startsWith(
                            name,
                            i
                    ) && (!word(name.codePointBefore(name.length()))
                            || end >= text.length()
                            || !word(text.codePointAt(end)))) {
                        return locate(
                            run,
                            i,
                            names.get(name)
                        );
                    }
                }
                inside = word;
            }
        }
        return null;
    }

    private static @Nullable Found locate(
        List<Leaf> run,
        int index,
        PlayerInfo info
    ) {
        int remaining = index;
        for (Leaf leaf : run) {
            if (remaining < leaf.text().length()) {
                return new Found(
                    leaf.node(),
                    remaining,
                    info
                );
            }
            remaining -= leaf.text().length();
        }
        return null;
    }

    private static boolean word(int codePoint) {
        return Character.isLetterOrDigit(codePoint)
            || codePoint == '_'
            || Character.getNumericValue(codePoint) != -1;
    }

    // Component tree //
        private static List<Component> arguments(TranslatableContents translatable) {
            Object[] args = translatable.getArgs();
            int count = translatable.getKey().equals("chat.type.text")
                ? Math.min(
                    args.length,
                    1
                )
                : args.length;
            List<Component> arguments = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                if (args[i] instanceof Component argument) {
                    arguments.add(argument);
                }
            }
            return arguments;
        }

        private static List<Component> children(Component node) {
            List<Component> children = new ArrayList<>();
            if (node.getContents() instanceof TranslatableContents translatable) {
                children.addAll(arguments(translatable));
            }
            children.addAll(node.getSiblings());
            return children;
        }

        private static @Nullable Component find(
            Component node,
            Predicate<Component> wanted
        ) {
            if (wanted.test(node)) {
                return node;
            }
            for (Component child : children(node)) {
                Component found = find(
                    child,
                    wanted
                );
                if (found != null) {
                    return found;
                }
            }
            return null;
        }

        private static Component literalArgs(Component component) {
            ComponentContents contents = component.getContents();
            if (contents instanceof TranslatableContents translatable) {
                Object[] args = translatable.getArgs().clone();
                for (int i = 0; i < args.length; i++) {
                    if (args[i] instanceof String text) {
                        args[i] = Component.literal(text);
                    } else if (args[i] instanceof Component argument) {
                        args[i] = literalArgs(argument);
                    }
                }
                contents = new TranslatableContents(
                    translatable.getKey(),
                    translatable.getFallback(),
                    args
                );
            }
            MutableComponent copy = MutableComponent.create(contents).setStyle(component.getStyle());
            component.getSiblings().forEach(sibling -> copy.append(literalArgs(sibling)));
            return copy;
        }

        private static Component rewrite(
            Component component,
            Component target,
            Function<Component, Component> change
        ) {
            if (component == target) {
                return change.apply(component);
            }
            ComponentContents contents = component.getContents();
            if (contents instanceof TranslatableContents translatable) {
                Object[] args = translatable.getArgs().clone();
                for (int i = 0; i < args.length; i++) {
                    if (args[i] instanceof Component argument) {
                        args[i] = rewrite(
                            argument,
                            target,
                            change
                        );
                    }
                }
                contents = new TranslatableContents(
                    translatable.getKey(),
                    translatable.getFallback(),
                    args
                );
            }
            MutableComponent copy = MutableComponent.create(contents).setStyle(component.getStyle());
            component.getSiblings().forEach(sibling -> copy.append(rewrite(
                sibling,
                target,
                change
            )));
            return copy;
        }
    // END Component tree //

    // Aliases //
        private static void learnAlias(Component message) {
            if (message.getContents() instanceof TranslatableContents translatable
                    && translatable.getKey().startsWith("chat.type.")) {
                return;
            }
            String text = message.getString();
            int space = text.indexOf(' ');
            if (space < 1 || !text.startsWith(
                    " is ",
                    space
            )) {
                return;
            }
            String profile = text.substring(space + " is ".length());
            String nickname = text.substring(
                0,
                space
            );
            if (PROFILE_NAME.matcher(profile).matches()
                    && !profile.equals(ChatConfig.get().heads.nameAliases.put(
                        nickname,
                        profile
                    ))) {
                ChatConfig.save();
            }
        }
    // END Aliases //
}
