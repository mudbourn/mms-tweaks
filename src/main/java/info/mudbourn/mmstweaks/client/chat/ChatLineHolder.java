package info.mudbourn.mmstweaks.client.chat;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.jspecify.annotations.Nullable;

public interface ChatLineHolder {

    @Nullable ChatLine mmsTweaks$line();

    void mmsTweaks$line(ChatLine line);

    static @Nullable ChatLine of(GuiMessage message) {
        return ((ChatLineHolder) (Object) message).mmsTweaks$line();
    }

    static GuiMessage attach(
        GuiMessage message,
        ChatLine line
    ) {
        ((ChatLineHolder) (Object) message).mmsTweaks$line(line);
        return message;
    }
}
