package info.mudbourn.mmstweaks.mixin.chat;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {

    @Accessor("allMessages")
    List<GuiMessage> mmsTweaks$all();

    @Accessor("trimmedMessages")
    List<GuiMessage.Line> mmsTweaks$trimmed();

    @Accessor("chatScrollbarPos")
    int mmsTweaks$scroll();

    @Accessor("chatScrollbarPos")
    void mmsTweaks$scroll(int value);

    @Invoker("addMessageToDisplayQueue")
    void mmsTweaks$display(GuiMessage message);

    @Invoker("addMessageToQueue")
    void mmsTweaks$queue(GuiMessage message);
}
