package info.mudbourn.mmstweaks.mixin.chat;

import info.mudbourn.mmstweaks.client.chat.ChatLine;
import info.mudbourn.mmstweaks.client.chat.ChatLineHolder;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiMessage.class)
public abstract class GuiMessageMixin implements ChatLineHolder {

    @Unique
    private @Nullable ChatLine mmsTweaks$chatLine;

    @Override
    public @Nullable ChatLine mmsTweaks$line() {
        return mmsTweaks$chatLine;
    }

    @Override
    public void mmsTweaks$line(ChatLine line) {
        mmsTweaks$chatLine = line;
    }
}
