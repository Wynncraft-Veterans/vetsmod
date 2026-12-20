package org.wynnvets.util;

import java.util.regex.Pattern;

/** The shape of a Minecraft username. */
public final class PlayerNames {

    /** 3 to 16 letters, digits or underscores. */
    public static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private PlayerNames() {}

    /** Whether the whole of {@code text} has the shape of a username; false for {@code null}. */
    public static boolean isUsername(String text) {
        return text != null && USERNAME.matcher(text).matches();
    }
}
