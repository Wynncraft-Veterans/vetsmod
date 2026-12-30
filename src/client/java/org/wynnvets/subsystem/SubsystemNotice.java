package org.wynnvets.subsystem;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.wynnvets.VetsmodSwitch;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.retro.RetroModeManager;

/**
 * Tells the player, in one red chat line, which parts of vetsmod a failure has switched off or
 * damaged ({@link Subsystem}), and to update. A part is named once per game start, or twice if it
 * was damaged first and went off later. One that breaks at startup therefore names itself again at
 * every start until the player has a vetsmod that works. The line waits for a player on
 * Wynncraft.
 *
 * <p>It must work when Wynntils has changed under vetsmod, so it uses nothing of Wynntils' and
 * prints with vanilla's own call, not {@link org.wynnvets.chat.ChatUtils ChatUtils}.</p>
 */
public final class SubsystemNotice {

    /** Where players get vetsmod, newest version first. */
    private static final String VERSIONS_PAGE = "https://modrinth.com/mod/vetsmod/versions";

    /** Wynncraft's hosts, as Wynntils' {@code ConnectionManager} knows them. */
    private static final Pattern WYNNCRAFT = Pattern.compile("(.*\\.)?wynncraft\\.(com|net|org)");

    private static boolean coreStopped = false;
    private static boolean retroStopped = false;
    private static boolean toldOfCore = false;

    private SubsystemNotice() {}

    /** Registers the client tick that prints the line. Call it once. */
    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
    }

    private static void tick(Minecraft client) {
        boolean coreOn = Subsystem.CORE.isOn();
        if (!coreOn && !coreStopped) {
            coreStopped = true;
            // The hooks already idle, but the sockets are still open.
            Subsystem.CORE.cleanUp(() -> ServerConnectionListener.stop());
        }
        if (!retroStopped && !(coreOn && Subsystem.RETRO.isOn())) {
            retroStopped = true;
            // Its pack is still loaded, and Wynntils' settings still changed.
            Subsystem.RETRO.cleanUp(() -> RetroModeManager.sync());
        }
        if (client.player == null || !mayTell()) return;
        List<Subsystem.Failure> untold = Subsystem.takeUntold();
        // Once all of vetsmod has stopped, its parts are no news.
        if (untold.isEmpty() || toldOfCore) return;
        toldOfCore = !coreOn;
        try {
            client.player.sendSystemMessage(line(untold, coreOn, wynntilsVersion()));
        } catch (RuntimeException | LinkageError e) {
            VetsLogger.error("Could not tell the player what is switched off", e);
        }
    }

    /**
     * Whether vetsmod may show itself here: on Wynncraft while it is turned on. With
     * {@link Subsystem#CORE} off Wynntils cannot be asked, so the server's address decides.
     */
    public static boolean mayTell() {
        if (Subsystem.CORE.isOn()) return ServerConnectionListener.enabledOnWynncraft();
        ServerData server = Minecraft.getInstance().getCurrentServer();
        return VetsmodSwitch.isEnabled() && server != null && isWynncraft(server.ip);
    }

    /** Whether a server list entry's address, port and all, is one of Wynncraft's. */
    // Package-private for unit tests. See SubsystemNoticeTest.
    static boolean isWynncraft(String address) {
        String host = ServerAddress.parseString(address).getHost().toLowerCase(Locale.ROOT);
        return WYNNCRAFT.matcher(host).matches();
    }

    /** What to answer a command whose part, {@code part}, is off. */
    public static String offUntilUpdated(Subsystem part) {
        return "Off until vetsmod is updated: " + part.displayName() + ".";
    }

    /**
     * Prints {@code why} in red, for a typed command that was stopped on its way to the server. A
     * {@code /wv} command has a source to answer through instead. Put a colon in it: while vetsmod
     * waits for its own {@code /gu stats}, a short line without one is taken for the guild's name
     * and hidden.
     */
    public static void refuse(String why) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        player.sendSystemMessage(Component.literal(why).withStyle(ChatFormatting.RED));
    }

    /**
     * The line for {@code failures}.
     *
     * @param failures what the player has not been told about, never empty
     * @param coreOn whether the rest of vetsmod still works
     * @param wynntilsVersion the Wynntils version to name
     */
    // Package-private for unit tests. See SubsystemNoticeTest.
    static Component line(
            List<Subsystem.Failure> failures, boolean coreOn, String wynntilsVersion) {
        boolean versionClash = failures.stream().allMatch(Subsystem.Failure::versionClash);
        String cause =
                versionClash
                        ? "Wynntils " + wynntilsVersion + " changed something vetsmod uses"
                        : "Something in vetsmod failed";
        List<String> effects = new ArrayList<>();
        if (coreOn) {
            String off = names(failures, true);
            String damaged = names(failures, false);
            if (!off.isEmpty()) effects.add("so these are off: " + off);
            if (!damaged.isEmpty()) effects.add("so these work only in part: " + damaged);
        } else {
            effects.add(
                    "so "
                            + Subsystem.CORE.displayName()
                            + " is off, "
                            + Subsystem.CHAT.displayName()
                            + " included");
        }
        MutableComponent text =
                Component.literal(
                                "[vetsmod] "
                                        + cause
                                        + ", "
                                        + String.join(", and ", effects)
                                        + ". Update vetsmod as soon as a newer version is out: ")
                        .withStyle(ChatFormatting.RED);
        return text.append(
                Component.literal(VERSIONS_PAGE)
                        .withStyle(
                                style ->
                                        style.withColor(ChatFormatting.AQUA)
                                                .withUnderlined(true)
                                                .withClickEvent(
                                                        new ClickEvent.OpenUrl(
                                                                URI.create(VERSIONS_PAGE)))));
    }

    /** The parts among {@code failures} that are off, or those that are not. */
    private static String names(List<Subsystem.Failure> failures, boolean off) {
        return failures.stream()
                .filter(failure -> failure.off() == off)
                .map(failure -> failure.subsystem().displayName())
                .collect(Collectors.joining(", "));
    }

    /** Asks Fabric Loader, as the class that knows Wynntils' own answer is Wynntils'. */
    private static String wynntilsVersion() {
        return FabricLoader.getInstance()
                .getModContainer("wynntils")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("(unknown version)");
    }
}
