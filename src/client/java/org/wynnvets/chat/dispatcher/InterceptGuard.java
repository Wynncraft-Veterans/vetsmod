package org.wynnvets.chat.dispatcher;

import java.util.Locale;
import java.util.Set;
import org.wynnvets.subsystem.Subsystem;
import org.wynnvets.subsystem.SubsystemNotice;

/**
 * Stands in front of {@link GuildChatDispatcher#intercept}, so that a Wynntils update which breaks
 * it neither crashes the game nor holds back the commands that are not vetsmod's.
 *
 * <p>A command only vetsmod knows is stopped with a red line when it fails, or once
 * {@link Subsystem#CHAT} or {@link Subsystem#CORE} is off, since what was typed after it may be
 * meant for staff alone. Every other command then goes to the server as if vetsmod were not there,
 * {@code /g} included.</p>
 *
 * <p>Uses nothing of Wynntils', so it still works when that is what broke. {@code /unlock} is
 * {@link org.wynnvets.mixin.client.command.UnlockCommandMixin UnlockCommandMixin}'s.</p>
 */
public final class InterceptGuard {

    /** The commands Wynncraft does not have. */
    // Package-private for unit tests. See InterceptGuardTest.
    static final Set<String> OWN =
            Set.of("a", "caution", "caution-go", "eject", "encourage", "v", "warn", "wg");

    private InterceptGuard() {}

    /**
     * Whether to stop {@code command} on its way to the server, as
     * {@link GuildChatDispatcher#intercept} decides while it works.
     *
     * @param command the command, without its leading {@code /}
     */
    public static boolean intercept(String command) {
        if (!Subsystem.CHAT.isOn() || !Subsystem.CORE.isOn()) {
            if (!OWN.contains(word(command)) || !SubsystemNotice.mayTell()) return false;
            Subsystem off = Subsystem.CORE.isOn() ? Subsystem.CHAT : Subsystem.CORE;
            SubsystemNotice.refuse("Not sent. " + SubsystemNotice.offUntilUpdated(off));
            return true;
        }
        // Null if it failed.
        Boolean taken = Subsystem.CHAT.attempt(() -> GuildChatDispatcher.intercept(command), null);
        if (taken != null) return taken;
        if (!OWN.contains(word(command))) return false;
        SubsystemNotice.refuse("Not sent: something in vetsmod failed on that command.");
        return true;
    }

    /** The command's first word, in lower case: the dispatcher ignores case too. */
    // Package-private for unit tests. See InterceptGuardTest.
    static String word(String command) {
        int space = command.indexOf(' ');
        return (space < 0 ? command : command.substring(0, space)).toLowerCase(Locale.ROOT);
    }
}
