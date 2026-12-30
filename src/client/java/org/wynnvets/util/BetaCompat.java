package org.wynnvets.util;

import com.wynntils.mc.extension.EntityExtension;
import com.wynntils.mc.extension.EntityRenderStateExtension;
import com.wynntils.utils.colors.CustomColor;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;
import org.wynnvets.logging.VetsLogger;

/**
 * What lets one vetsmod jar run beside every Wynntils 5.0.0 beta it supports, while Wynntils
 * changes things from one beta to the next. All of it is temporary, in marked blocks; delete the
 * class with the last of them:
 *
 * <ul>
 *   <li>{@code PATCH(wynntils-beta7-compat)}: each name Wynntils changed after beta.7 is looked up
 *       by its new name, then its old one. With neither there, the caller gets a
 *       {@link LinkageError} naming both, as it would from a direct call; it is not caught or
 *       logged here.</li>
 *   <li>{@code PATCH(wynntils-beta-watch-<number>)}: an open Wynntils pull request that would
 *       change what a vetsmod feature shows without breaking it. Each check looks for the effect,
 *       not for a version, and logs one warning per game start when it sees it.</li>
 * </ul>
 */
public final class BetaCompat {

    private BetaCompat() {}

    // BEGIN PATCH(wynntils-beta-watch-4044): TODO: remove once Wynntils' #4044 has landed
    // and been handled, or was closed.
    /**
     * Watches for Wynntils' #4044, which lists only the online members of the player's guild.
     *
     * @param listed how many members Wynntils lists
     * @param roster how many the guild has, or 0 while that is not known
     */
    public static void checkGuildMembers(int listed, int roster) {
        if (listsTooFew(listed, roster)) {
            warnOnce(
                    4044,
                    "Wynntils lists "
                            + listed
                            + " of the guild's "
                            + roster
                            + " members, so /wv distribute suggests only those");
        }
    }

    // Package-private for unit tests. See BetaCompatTest.
    static boolean listsTooFew(int listed, int roster) {
        return listed * 2 < roster;
    }

    // END PATCH(wynntils-beta-watch-4044)

    // BEGIN PATCH(wynntils-beta-watch-4327): TODO: remove once Wynntils' #4327 has landed
    // and been handled, or was closed.
    /**
     * Watches for Wynntils' #4327, which takes vetsmod's compact gold badge for the Pets one and
     * draws that in full.
     *
     * @param shown a line vetsmod sent, as the chat is about to store it
     */
    public static void checkOwnLine(String shown) {
        if (opensWithPetsBadge(shown)) {
            warnOnce(4327, "Wynntils put the Pets badge on one of vetsmod's chat lines");
        }
    }

    // Package-private for unit tests. See BetaCompatTest.
    static boolean opensWithPetsBadge(String shown) {
        return shown.startsWith("\uDAFF\uDFFC\uE016");
    }

    // END PATCH(wynntils-beta-watch-4327)

    // BEGIN PATCH(wynntils-beta-watch-4064): TODO: remove once Wynntils' #4064 has landed
    // and been handled, or was closed.
    /**
     * Watches for Wynntils' #4064, which removes a line's breaks before vetsmod gets it. A link
     * broken across lines then holds a space that cannot be told from a typed one.
     *
     * @param rawPlain a guild chat line as Wynntils hands it over, without formatting
     */
    public static void checkGuildLine(String rawPlain) {
        if (lostItsBreaks(rawPlain)) {
            warnOnce(
                    4064,
                    "A long guild chat line came without its line breaks, so a link that was"
                            + " broken across them reaches the bridge with a space in it");
        }
    }

    // Package-private for unit tests. See BetaCompatTest.
    static boolean lostItsBreaks(String rawPlain) {
        // Wynncraft breaks its lines well before 90 characters.
        return rawPlain.length() > 160 && rawPlain.indexOf('\n') < 0 && rawPlain.contains("://");
    }

    // END PATCH(wynntils-beta-watch-4064)

    // BEGIN PATCH(wynntils-beta-watch): TODO: remove with the last wynntils-beta-watch-* check,
    // along with their item in the class Javadoc.
    private static final Set<Integer> WARNED = ConcurrentHashMap.newKeySet();

    // Package-private for unit tests. See BetaCompatTest.
    static boolean warnOnce(int pullRequest, String effect) {
        if (!WARNED.add(pullRequest)) return false;
        VetsLogger.warn(
                "{}. Wynntils' #{} would do this; if it has landed, vetsmod needs an update.",
                effect,
                pullRequest);
        return true;
    }

    // END PATCH(wynntils-beta-watch)

    // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete
    // this block and its item in the class Javadoc, and call the methods by their new names, the
    // old ones prefixed wynntils$.
    private static final String EVENTS = "com.wynntils.mc.event.";

    /**
     * Whether Wynntils has an event under its new name.
     *
     * @param newName the event class's simple name after beta.7
     * @param oldName its simple name up to beta.7
     * @return {@code true} to listen for the new one, {@code false} for the old one
     * @throws NoClassDefFoundError if Wynntils has neither
     */
    public static boolean hasNewEvent(String newName, String oldName) {
        return hasNewClass(EVENTS + newName, EVENTS + oldName);
    }

    // Package-private for unit tests. See BetaCompatTest.
    static boolean hasNewClass(String newName, String oldName) {
        if (exists(newName)) return true;
        if (exists(oldName)) return false;
        throw new NoClassDefFoundError(
                "Wynntils has neither " + newName + " nor " + oldName + ", its older name");
    }

    private static boolean exists(String className) {
        try {
            Class.forName(className, false, BetaCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** {@code EntityExtension.getGlowColor()}. */
    public static CustomColor getGlowColor(EntityExtension entity) {
        try {
            return (CustomColor) GetGlowColor.METHOD.invokeExact(entity);
        } catch (Throwable t) {
            throw unchecked(t);
        }
    }

    /** {@code EntityExtension.setGlowColor(CustomColor)}. */
    public static void setGlowColor(EntityExtension entity, CustomColor colour) {
        try {
            SetGlowColor.METHOD.invokeExact(entity, colour);
        } catch (Throwable t) {
            throw unchecked(t);
        }
    }

    /** {@code EntityRenderStateExtension.getEntity()}. */
    public static Entity getEntity(EntityRenderStateExtension state) {
        try {
            return (Entity) GetEntity.METHOD.invokeExact(state);
        } catch (Throwable t) {
            throw unchecked(t);
        }
    }

    // One holder per method, so that each is looked up when it is first called and a missing one
    // fails its own callers alone. A static final handle also costs no more than a direct call,
    // and these run for every entity on every frame.
    private static final class GetGlowColor {
        static final MethodHandle METHOD =
                method(
                        EntityExtension.class,
                        "getGlowColor",
                        MethodType.methodType(CustomColor.class));
    }

    private static final class SetGlowColor {
        static final MethodHandle METHOD =
                method(
                        EntityExtension.class,
                        "setGlowColor",
                        MethodType.methodType(void.class, CustomColor.class));
    }

    private static final class GetEntity {
        static final MethodHandle METHOD =
                method(
                        EntityRenderStateExtension.class,
                        "getEntity",
                        MethodType.methodType(Entity.class));
    }

    /**
     * A method Wynntils adds to a Minecraft class through an interface of its own.
     *
     * @param extension the interface
     * @param oldName the method's name up to beta.7; after it, the same with {@code wynntils$} in
     *     front
     * @param type its parameters and return type, the same under both names
     * @return the method under whichever name the interface has
     * @throws NoSuchMethodError if it has neither
     */
    // Package-private for unit tests. See BetaCompatTest.
    static MethodHandle method(Class<?> extension, String oldName, MethodType type) {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        String newName = "wynntils$" + oldName;
        try {
            return lookup.findVirtual(extension, newName, type);
        } catch (NoSuchMethodException | IllegalAccessException noNewName) {
            try {
                return lookup.findVirtual(extension, oldName, type);
            } catch (NoSuchMethodException | IllegalAccessException noOldName) {
                throw new NoSuchMethodError(
                        extension.getName()
                                + " has neither "
                                + newName
                                + type
                                + " nor "
                                + oldName
                                + ", its older name");
            }
        }
    }

    /** Rethrows what a call through a handle threw; none of the methods declares an exception. */
    private static RuntimeException unchecked(Throwable t) {
        if (t instanceof Error error) throw error;
        if (t instanceof RuntimeException exception) throw exception;
        throw new IllegalStateException(t);
    }

    // END PATCH(wynntils-beta7-compat)
}
