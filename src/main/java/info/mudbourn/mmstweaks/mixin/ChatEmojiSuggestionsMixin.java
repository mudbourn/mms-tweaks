package info.mudbourn.mmstweaks.mixin;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import info.mudbourn.mmstweaks.client.ChatEmoji;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandSuggestions.class)
public abstract class ChatEmojiSuggestionsMixin {

    @Unique
    private static final Pattern MMS_TWEAKS$PARTIAL = Pattern.compile("(?:^|\\s):([a-zA-Z0-9_+\\-]{2,})$");

    @Shadow
    @Final
    EditBox input;

    @Shadow
    @Final
    private boolean commandsOnly;

    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    public abstract void showSuggestions(boolean narrateFirstSuggestion);

    @Inject(
        method = "updateCommandInfo",
        at = @At("TAIL")
    )
    private void mmsTweaks$suggestEmoji(CallbackInfo ci) {
        String text = input.getValue();
        if (commandsOnly || text.startsWith("/")) {
            return;
        }
        String typed = text.substring(
            0,
            input.getCursorPosition()
        );
        Matcher m = MMS_TWEAKS$PARTIAL.matcher(typed);
        if (!m.find()) {
            return;
        }
        SuggestionsBuilder builder = new SuggestionsBuilder(
            typed,
            m.start(1) - 1
        );
        for (Map.Entry<String, String> e : ChatEmoji.matching(
            m.group(1),
            40
        )) {
            Message tooltip = Component.literal(e.getValue());

            builder.suggest(
                ":" + e.getKey() + ":",
                tooltip
            );
        }
        pendingSuggestions = builder.buildFuture();

        pendingSuggestions.thenRun(() -> showSuggestions(false));
    }
}
