package org.wynnvets.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import org.wynnvets.subsystem.Subsystem;

/**
 * The client command tree builds: the "does not crash for every user on join" bar. Fabric runs
 * {@link CommandRegistry#register} on every login, for every user, whatever their tier or debug
 * setting, and a throw while it builds a subtree loses that subtree. The first test builds the
 * whole tree into a fresh dispatcher, as Fabric does, and checks that {@code /wv} holds every
 * subtree. Building it reads only the suggestion providers it attaches; a method reference or
 * lambda does not initialise the class it names until it runs.
 *
 * <p>The others run a made-up command through {@link CommandRegistry#guarded}, with a source that
 * records only the errors it is sent.</p>
 */
class CommandRegistryTest {

    @Test
    void theWholeTreeBuildsWithEverySubtree() {
        CommandDispatcher<FabricClientCommandSource> dispatcher = new CommandDispatcher<>();
        CommandRegistry.register(dispatcher);

        assertNotNull(dispatcher.getRoot().getChild("motd"), "/motd");
        CommandNode<FabricClientCommandSource> wv =
                dispatcher.getRoot().getChild(CommandRegistry.WV);
        assertNotNull(wv, "/wv");
        for (String subtree :
                List.of(
                        "config",
                        "help",
                        "check",
                        "invite-force",
                        "return",
                        "list",
                        "staff",
                        "motd",
                        "anni",
                        "line",
                        "debug",
                        "distribute",
                        "laurels",
                        "retro",
                        "extras")) {
            assertNotNull(wv.getChild(subtree), subtree);
        }
    }

    @Test
    void aCommandWhoseMethodIsGoneAnswersWithAnError() throws CommandSyntaxException {
        List<Component> errors = new ArrayList<>();
        CommandDispatcher<FabricClientCommandSource> dispatcher =
                guarded(
                        ClientCommands.literal("root")
                                .then(
                                        ClientCommands.literal("broken")
                                                .executes(
                                                        ctx -> {
                                                            throw new NoSuchMethodError("gone");
                                                        })));

        assertEquals(0, dispatcher.execute("root broken", source(errors)));
        assertEquals(1, errors.size());
        assertTrue(Subsystem.DEBUG.isOn());
    }

    @Test
    void aGateWhoseMethodIsGoneFails() {
        CommandDispatcher<FabricClientCommandSource> dispatcher =
                guarded(
                        ClientCommands.literal("root")
                                .then(
                                        ClientCommands.literal("broken")
                                                .requires(
                                                        src -> {
                                                            throw new NoClassDefFoundError("gone");
                                                        })));

        assertFalse(
                dispatcher
                        .getRoot()
                        .getChild("root")
                        .getChild("broken")
                        .canUse(source(new ArrayList<>())));
        assertTrue(Subsystem.DEBUG.isOn());
    }

    @Test
    void suggestionsWhoseMethodIsGoneAreEmpty() {
        CommandDispatcher<FabricClientCommandSource> dispatcher =
                guarded(
                        ClientCommands.literal("root")
                                .then(
                                        ClientCommands.argument("n", IntegerArgumentType.integer())
                                                .suggests(
                                                        (ctx, b) -> {
                                                            throw new NoSuchMethodError("gone");
                                                        })));

        assertTrue(
                dispatcher
                        .getCompletionSuggestions(
                                dispatcher.parse("root ", source(new ArrayList<>())))
                        .join()
                        .isEmpty());
        assertTrue(Subsystem.DEBUG.isOn());
    }

    @Test
    void aGuardedTreeKeepsItsArgumentsAndResults() throws CommandSyntaxException {
        CommandDispatcher<FabricClientCommandSource> dispatcher =
                guarded(
                        ClientCommands.literal("add")
                                .then(
                                        ClientCommands.argument("n", IntegerArgumentType.integer())
                                                .suggests((ctx, b) -> b.suggest(7).buildFuture())
                                                .executes(
                                                        ctx ->
                                                                IntegerArgumentType.getInteger(
                                                                                ctx, "n")
                                                                        + 1)));

        FabricClientCommandSource source = source(new ArrayList<>());
        assertEquals(42, dispatcher.execute("add 41", source));
        assertEquals(
                "7",
                dispatcher
                        .getCompletionSuggestions(dispatcher.parse("add ", source))
                        .join()
                        .getList()
                        .getFirst()
                        .getText());
    }

    private static CommandDispatcher<FabricClientCommandSource> guarded(
            LiteralArgumentBuilder<FabricClientCommandSource> tree) {
        CommandDispatcher<FabricClientCommandSource> dispatcher = new CommandDispatcher<>();
        dispatcher
                .getRoot()
                .addChild(CommandRegistry.guarded(tree.build(), Subsystem.DEBUG).build());
        return dispatcher;
    }

    private static FabricClientCommandSource source(List<Component> errors) {
        return (FabricClientCommandSource)
                Proxy.newProxyInstance(
                        CommandRegistryTest.class.getClassLoader(),
                        new Class<?>[] {FabricClientCommandSource.class},
                        (proxy, method, args) -> {
                            if (method.getName().equals("sendError")) {
                                errors.add((Component) args[0]);
                            }
                            return null;
                        });
    }
}
