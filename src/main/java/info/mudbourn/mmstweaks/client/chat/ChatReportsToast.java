package info.mudbourn.mmstweaks.client.chat;

import info.mudbourn.mmstweaks.net.ChatReportsOff;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

public final class ChatReportsToast {

    private ChatReportsToast() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(
            ChatReportsOff.TYPE,
            (payload, context) -> {
                ChatSafety.reportsOff();
                context.client().gui.toastManager().addToast(new SystemToast(
                    SystemToast.SystemToastId.UNSECURE_SERVER_WARNING,
                    Component.translatable("mms_tweaks.chat.reports_off.title"),
                    Component.translatable("mms_tweaks.chat.reports_off.body")
                ));
            }
        );
    }
}
