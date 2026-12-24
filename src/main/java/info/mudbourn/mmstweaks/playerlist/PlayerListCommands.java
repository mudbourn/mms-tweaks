package info.mudbourn.mmstweaks.playerlist;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collection;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerListCommands {

    private static final SimpleCommandExceptionType UNKNOWN_STYLE = new SimpleCommandExceptionType(
        Component.translatableWithFallback(
            "mms_tweaks.playerlist.unknown",
            "This style does not exist"
        )
    );

    private PlayerListCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> {
            dispatcher.register(Commands.literal("styledplayerlist")
                .then(Commands.literal("switch")
                    .then(style().executes(PlayerListCommands::switchOwn)))
                .then(Commands.literal("switchothers")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.argument(
                        "targets",
                        EntityArgument.players()
                    ).then(style().executes(PlayerListCommands::switchOthers))))
                .then(Commands.literal("reload")
                    .requires(Commands.hasPermission(Commands.LEVEL_ADMINS))
                    .executes(PlayerListCommands::reload)));

            dispatcher.register(Commands.literal("plstyle")
                .then(style().executes(PlayerListCommands::switchOwn)));
        });
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> style() {
        return Commands.argument(
            "style",
            StringArgumentType.word()
        ).suggests((context, builder) -> SharedSuggestionProvider.suggest(
            PlayerListConfig.get().styles.keySet(),
            builder
        ));
    }

    private static int switchOwn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        apply(
            context,
            List.of(player),
            "mms_tweaks.playerlist.switched",
            "Your player list style has been changed to: %s"
        );
        return 1;
    }

    private static int switchOthers(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(
            context,
            "targets"
        );
        apply(
            context,
            targets,
            "mms_tweaks.playerlist.switched_others",
            "Changed player list style of targets to %s"
        );
        return targets.size();
    }

    private static void apply(
        CommandContext<CommandSourceStack> context,
        Collection<ServerPlayer> targets,
        String key,
        String fallback
    ) throws CommandSyntaxException {
        String id = StringArgumentType.getString(
            context,
            "style"
        );
        PlayerListStyle style = PlayerListConfig.get().styles.get(id);
        if (style == null) {
            throw UNKNOWN_STYLE.create();
        }

        for (ServerPlayer player : targets) {
            TabList.choose(
                player,
                id
            );
        }
        context.getSource().sendSuccess(
            () -> Component.translatableWithFallback(
                key,
                fallback,
                Component.literal(style.name).withStyle(ChatFormatting.GOLD)
            ),
            false
        );
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean loaded = PlayerListConfig.load();
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            TabList.send(
                source.getServer(),
                player
            );
        }
        if (!loaded) {
            source.sendFailure(Component.translatableWithFallback(
                "mms_tweaks.playerlist.reload_failed",
                "Parts of playerlist.json could not be read, see the server log"
            ));
            return 0;
        }
        source.sendSuccess(
            () -> Component.translatableWithFallback(
                "mms_tweaks.playerlist.reloaded",
                "Reloaded the player list config"
            ),
            false
        );
        return 1;
    }
}
