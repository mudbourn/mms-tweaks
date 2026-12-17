package info.mudbourn.mmstweaks.command.tier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import info.mudbourn.mmstweaks.MmsTweaks;
import info.mudbourn.mmstweaks.mixin.command.CommandNodeAccessor;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class TeleportGate {

    private static final Identifier PHASE = Identifier.fromNamespaceAndPath(
        MmsTweaks.MOD_ID,
        "teleport_gate"
    );

    private static final String ESSENTIAL_ROOT = "essentialcommands";

    private static final List<String> TELEPORTS = List.of(
        "home",
        "back",
        "bed",
        "spawn",
        "warp",
        "tpa",
        "tpahere"
    );

    private TeleportGate() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.addPhaseOrdering(
            Event.DEFAULT_PHASE,
            PHASE
        );

        CommandRegistrationCallback.EVENT.register(
            PHASE,
            (dispatcher, context, environment) -> apply(dispatcher)
        );
    }

    private static void apply(CommandDispatcher<CommandSourceStack> dispatcher) {
        restrict(dispatcher.getRoot());

        CommandNode<CommandSourceStack> essential = dispatcher.getRoot().getChild(ESSENTIAL_ROOT);

        if (essential != null) {
            restrict(essential);
        }
    }

    @SuppressWarnings("unchecked")
    private static void restrict(CommandNode<CommandSourceStack> parent) {
        for (String name : TELEPORTS) {
            CommandNode<CommandSourceStack> node = parent.getChild(name);

            if (node != null) {
                ((CommandNodeAccessor<CommandSourceStack>) node).mmsTweaks$setRequirement(
                    Tiers.atLeast(Tier.MODERATOR).and(node.getRequirement())
                );
            }
        }
    }
}
