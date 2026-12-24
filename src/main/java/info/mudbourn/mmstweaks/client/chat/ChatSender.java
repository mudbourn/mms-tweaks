package info.mudbourn.mmstweaks.client.chat;

import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityTypes;
import org.jspecify.annotations.Nullable;

public final class ChatSender {

    private static final Set<String> CHAT_KEYS = Set.of(
        "chat.type.text",
        "chat.type.emote",
        "chat.type.announcement",
        "chat.type.team.text",
        "chat.type.team.sent",
        "commands.message.display.incoming"
    );

    private ChatSender() {
    }

    public static @Nullable UUID of(Component message) {
        if (!(message.getContents() instanceof TranslatableContents translatable)
                || !CHAT_KEYS.contains(translatable.getKey())) {
            return null;
        }
        Object[] args = translatable.getArgs();
        int index = translatable.getKey().startsWith("chat.type.team.")
            ? 1
            : 0;
        return args.length > index && args[index] instanceof Component name
            ? player(name)
            : null;
    }

    private static @Nullable UUID player(Component component) {
        if (component.getStyle().getHoverEvent() instanceof HoverEvent.ShowEntity shown
                && shown.entity().type == EntityTypes.PLAYER) {
            return shown.entity().uuid;
        }
        for (Component sibling : component.getSiblings()) {
            UUID found = player(sibling);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
