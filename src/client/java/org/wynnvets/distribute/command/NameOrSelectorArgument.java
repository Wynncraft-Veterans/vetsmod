package org.wynnvets.distribute.command;

import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collection;
import java.util.List;

/**
 * Brigadier argument type for the {@code <name>} of {@code /wv distribute}: one non-empty token,
 * up to the next space.
 * {@link com.mojang.brigadier.arguments.StringArgumentType#string() StringArgumentType.string()}
 * won't do, because unquoted it takes only {@code [0-9A-Za-z_.+-]} and fails at the {@code @} of
 * {@code @random}.
 *
 * <p>Which selectors exist is not checked here;
 * {@link org.wynnvets.distribute.DistributeCommands DistributeCommands} tells a selector from a
 * username, so a new selector needs no change in this class.</p>
 */
public final class NameOrSelectorArgument implements ArgumentType<String> {

    private static final NameOrSelectorArgument INSTANCE = new NameOrSelectorArgument();

    private static final Collection<String> EXAMPLES = List.of("PlayerName", "@random");

    private static final SimpleCommandExceptionType EMPTY =
            new SimpleCommandExceptionType(
                    new LiteralMessage("Expected a member name or @selector"));

    private NameOrSelectorArgument() {}

    public static NameOrSelectorArgument nameOrSelector() {
        return INSTANCE;
    }

    /** The token parsed for the argument called {@code name}. */
    public static String get(CommandContext<?> ctx, String name) {
        return ctx.getArgument(name, String.class);
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        final int start = reader.getCursor();
        // Brigadier separates arguments by a literal space only.
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        if (reader.getCursor() == start) {
            throw EMPTY.createWithContext(reader);
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
