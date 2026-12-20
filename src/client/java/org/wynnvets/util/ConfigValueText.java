package org.wynnvets.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * The chat line that shows a config key and its value ("key = value", "key set to value"), as
 * {@code /wv config} and {@code /wv debug} print it.
 *
 * <p>Each line is a GRAY label with exactly one sibling, the value, whose colour its kind sets. A
 * label and value joined in one run would read the same as plain text but lose that colour.</p>
 */
public final class ConfigValueText {

    private ConfigValueText() {}

    /** Whether the line stands alone or is one key among many under a header. */
    public enum Form {
        /** One key among many. Indented, so the block reads as belonging to its header. */
        LIST("  "),
        /** A line about a single key, flush left. */
        SINGLE("");

        private final String indent;

        Form(String indent) {
            this.indent = indent;
        }
    }

    /** How a line introduces its value. */
    public enum Verb {
        /** Reporting the current value. */
        EQUALS(" = "),
        /** Acknowledging a value the player just set. */
        SET_TO(" set to "),
        /** Acknowledging a return to the compiled default. */
        RESET_TO(" reset to ");

        private final String text;

        Verb(String text) {
            this.text = text;
        }
    }

    /** {@code "  key = "}, {@code "key set to "}, and so on. */
    private static String label(Form form, String key, Verb verb) {
        return form.indent + key + verb.text;
    }

    /** The GRAY label with the value as its single sibling. */
    private static Component line(Form form, String key, Verb verb, Component value) {
        return Component.literal(label(form, key, verb))
                .withStyle(ChatFormatting.GRAY)
                .append(value);
    }

    /** GREEN when true, RED when false. */
    public static Component booleanLine(Form form, String key, Verb verb, boolean value) {
        return line(form, key, verb, booleanValue(value));
    }

    /** AQUA, whatever the number. */
    public static Component intLine(Form form, String key, Verb verb, long value) {
        return line(
                form,
                key,
                verb,
                Component.literal(String.valueOf(value)).withStyle(ChatFormatting.AQUA));
    }

    /** A YELLOW {@code "default"} when {@code null}, otherwise the boolean colours. */
    public static Component triStateLine(Form form, String key, Verb verb, Boolean value) {
        Component rendered =
                value == null
                        ? Component.literal("default").withStyle(ChatFormatting.YELLOW)
                        : booleanValue(value);
        return line(form, key, verb, rendered);
    }

    /**
     * The value arrives already styled and is appended untouched: only the caller knows whether the
     * key holds a colour name, and how to resolve one.
     */
    public static Component stringLine(Form form, String key, Verb verb, Component value) {
        return line(form, key, verb, value);
    }

    private static Component booleanValue(boolean value) {
        return Component.literal(String.valueOf(value))
                .withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
    }
}
