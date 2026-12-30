package org.wynnvets.retro;

import com.wynntils.utils.mc.McUtils;
import java.io.IOException;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.wynnvets.VetsmodSwitch;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.listeners.ServerConnectionListener;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.rendering.panorama.HostedPanorama;
import org.wynnvets.rendering.panorama.PanoramaDownloads;
import org.wynnvets.retro.manifest.RetroManifest;
import org.wynnvets.retro.manifest.RetroPart;
import org.wynnvets.retro.pack.OldClientFetch;
import org.wynnvets.retro.pack.RetroPackInjector;
import org.wynnvets.subsystem.Subsystem;

/**
 * The retro mode's state: whether the player turned it on, whether the retro pack is drawn right
 * now, and whether a failure has stopped it for the session.
 *
 * <p>The setting is {@link VetsConfigKeys#RETRO_TEXTURES}; only {@link #setEnabled} writes it,
 * because a change shows only after the resource reload that method starts. {@link
 * org.wynnvets.retro.pack.RetroPackInjector RetroPackInjector} adds the pack to each reload and
 * reports back here when a reload starts, when one with a non-empty retro pack has finished
 * ({@link #isPackLive()}), and when a generation, or a reload with such a pack in it, failed
 * ({@link #latch}).</p>
 *
 * <p>The latch protects the player's resource packs: Minecraft answers a failed reload by
 * deselecting every pack and saving {@code options.txt}, so after either failure no further reload
 * gets a retro pack, and the Wynntils settings retro changed go back
 * ({@link WynntilsConfigOverrides}). Wynntils listeners that could not register latch it too
 * ({@link org.wynnvets.listeners.WynntilsEventListener#register() WynntilsEventListener.register}),
 * since retro would draw only some of what it means to. It holds until the game restarts; the
 * setting is left as it was, so the next launch tries again.</p>
 *
 * <p>The fields are read on the render thread and written from the reload's threads too, so each is
 * volatile. The live flag and the reload count change together, under the class lock, so a reload
 * that finishes late cannot mark the next one live.</p>
 *
 * <p>It also keeps what the code that draws reads (the rule file, {@link #manifest()}; the latest
 * generation's report, {@link #lastReport()}; the parts that are on, {@link #partsOn()}), and
 * starts retro's downloads ({@link #startDownloads}).</p>
 */
public final class RetroModeManager {

    /** Whether the last finished reload included a retro pack that had files in it. */
    private static volatile boolean packLive;

    /** How many reloads have started this session; guarded by the class lock. */
    private static int reloads;

    /** Why retro stopped for the session, or {@code null} while it has not. */
    private static volatile String latchReason;

    /** The latest generation's report, or {@code null} before the first this session. */
    private static volatile RetroReport lastReport;

    /** The rule file as {@link #manifest()} parsed it, or {@code null} before its first call. */
    private static volatile RetroManifest manifest;

    /** The parts on, or {@code null} before the first ask; written under the class lock. */
    private static volatile Set<RetroPart> partsOn;

    private RetroModeManager() {}

    /** What {@link #setEnabled} or {@link #setPartsOff} did about the resources. */
    public enum Outcome {
        /** The pack list changes, so a resource reload has been queued. */
        RELOADING,
        /**
         * On, and the old clients' textures are downloading first (once); the reload follows when
         * they arrive, or fail to.
         */
        FETCHING,
        /** The loaded resources already match the setting. */
        UNCHANGED,
        /** On, but no Wynncraft pack is loaded for the retro pack to sit above yet. */
        NO_WYNNCRAFT_PACK,
        /** On, but a failure has stopped retro until the game restarts. */
        LATCHED
    }

    /** Whether the player has turned retro textures on. */
    public static boolean isEnabled() {
        return VetsConfig.get(VetsConfigKeys.RETRO_TEXTURES);
    }

    /**
     * Whether the next reload gets a retro pack: on, not stopped for the session, and vetsmod
     * turned on ({@link VetsmodSwitch}) and working ({@link Subsystem#CORE}).
     */
    public static boolean isActive() {
        return isEnabled()
                && latchReason() == null
                && VetsmodSwitch.isEnabled()
                && Subsystem.CORE.isOn();
    }

    /**
     * Whether retro art is drawn right now: the last reload to finish included a retro pack with
     * files in it. A reload clears this as it starts, so it is {@code false} while one runs.
     * Anything retro draws on top of Wynncraft's own art gates on this, so it never paints over art
     * the pack did not replace.
     */
    public static boolean isPackLive() {
        return packLive;
    }

    /**
     * Whether retro art is drawn right now and vetsmod acts
     * ({@link ServerConnectionListener#enabledOnWynncraft()}). The pack can stay live
     * elsewhere: Wynntils' preloaded copy of Wynncraft's pack, and the retro pack above it, stay
     * loaded in singleplayer. A mixin that runs on every server asks this before it acts, as
     * Wynntils' events do not reach it there. It is cheap, and safe before the client has started,
     * when the answer is {@code false}.
     */
    public static boolean isLiveOnWynncraft() {
        return packLive && ServerConnectionListener.enabledOnWynncraft();
    }

    /**
     * The parts of retro that are on, unmodifiable: every part but those
     * {@link VetsConfigKeys#RETRO_PARTS_OFF} names. It is read from the setting once, and after
     * that only {@link #setPartsOff} changes it, because a slot asks every frame. A setting that
     * cannot be read leaves every part on.
     */
    public static Set<RetroPart> partsOn() {
        Set<RetroPart> known = partsOn;
        if (known != null) return known;
        synchronized (RetroModeManager.class) {
            if (partsOn == null) partsOn = RetroPart.allBut(RetroPart.parseOff(storedPartsOff()));
            return partsOn;
        }
    }

    private static String storedPartsOff() {
        try {
            return VetsConfig.getString(VetsConfigKeys.RETRO_PARTS_OFF);
        } catch (RuntimeException | LinkageError e) {
            return "";
        }
    }

    /** Whether a part of retro is on, whether or not retro is. */
    public static boolean isPartOn(RetroPart part) {
        return partsOn().contains(part);
    }

    /** {@link #isPackLive()}, and the part is on. */
    public static boolean isPartLive(RetroPart part) {
        return packLive && isPartOn(part);
    }

    /** {@link #isLiveOnWynncraft()}, and the part is on. */
    public static boolean isPartLiveOnWynncraft(RetroPart part) {
        return isPartOn(part) && isLiveOnWynncraft();
    }

    /**
     * The rule file, for the code that reads it while drawing: parsed on the first call and kept
     * for the session, since it ships in the jar. When it cannot be read, a warning is logged once
     * and the rules are empty, so every reader does nothing; the pack generator reads the file
     * itself, and stops retro when it cannot.
     */
    public static RetroManifest manifest() {
        RetroManifest loaded = manifest;
        if (loaded != null) return loaded;
        synchronized (RetroModeManager.class) {
            if (manifest == null) {
                try {
                    manifest = RetroManifest.load();
                } catch (IOException | RuntimeException e) {
                    VetsLogger.warn("Retro: could not read retro.yml; nothing is drawn", e);
                    manifest = RetroManifest.empty();
                }
            }
            return manifest;
        }
    }

    /** Why retro stopped for the session, or {@code null} while it has not. */
    public static String latchReason() {
        if (latchReason != null || Subsystem.RETRO.isOn()) return latchReason;
        return "part of it no longer works";
    }

    /** The latest generation's report, or {@code null} before the first this session. */
    public static RetroReport lastReport() {
        return lastReport;
    }

    /** The latest generation's report while {@link #isPackLive()}, otherwise {@code null}. */
    public static RetroReport liveReport() {
        RetroReport report = lastReport;
        return packLive ? report : null;
    }

    /**
     * Turns retro textures on or off, stores the choice, and {@link #sync()}s. Render thread only.
     *
     * @param enabled whether retro textures should be on
     * @return what happened to the resources; {@link Outcome#LATCHED} whenever {@code enabled}
     *     meets a stopped session, even if a reload was queued to drop an empty retro pack
     */
    public static Outcome setEnabled(boolean enabled) {
        VetsConfig.set(VetsConfigKeys.RETRO_TEXTURES, enabled);
        return sync();
    }

    /**
     * Brings the loaded packs in line with {@link #isActive()}, after a change to the setting or to
     * {@link VetsmodSwitch}'s. It starts a resource reload when the packs no longer match: active,
     * with a Wynncraft pack loaded and no retro pack, or otherwise with a retro pack still loaded.
     * The reload is queued on the render thread. With no Wynncraft pack yet, the next reload that
     * brings one (joining Wynncraft) adds the retro pack. It also changes the
     * {@code wynntils_config} settings while retro is active, or puts them back
     * ({@link WynntilsConfigOverrides}). Render thread only.
     *
     * @return what happened to the resources, as {@link #setEnabled} returns it
     */
    public static Outcome sync() {
        if (isActive()) {
            WynntilsConfigOverrides.apply();
        } else {
            WynntilsConfigOverrides.restore();
        }
        boolean active = isActive();
        boolean wynncraft = RetroPackInjector.isWynncraftLoaded();
        boolean reload = (active && wynncraft) != RetroPackInjector.isRetroLoaded();
        // A fetch of the old clients' files reloads when it ends, so the reload waits for it.
        boolean fetching = active && startDownloads();
        if (reload && !fetching) {
            Minecraft mc = McUtils.mc();
            mc.execute(mc::reloadResourcePacks);
        }
        return enableOutcome(isEnabled(), latchReason() != null, fetching, reload, wynncraft);
    }

    /**
     * What turning retro on or off did about the resources.
     *
     * @param enabled whether retro is now on
     * @param latched whether a failure has stopped retro until the game restarts
     * @param fetching whether a fetch of the old clients' files started, which queues the reload
     * @param reload whether the loaded packs no longer match the setting
     * @param wynncraftLoaded whether a Wynncraft pack is loaded
     * @return the outcome
     */
    // Package-private for unit tests. See RetroModeManagerTest.
    static Outcome enableOutcome(
            boolean enabled,
            boolean latched,
            boolean fetching,
            boolean reload,
            boolean wynncraftLoaded) {
        if (enabled && latched) return Outcome.LATCHED;
        // Without Wynncraft's pack the fetched textures show only once it loads.
        if (fetching && wynncraftLoaded) return Outcome.FETCHING;
        if (reload) return Outcome.RELOADING;
        if (enabled && !wynncraftLoaded) return Outcome.NO_WYNNCRAFT_PACK;
        return Outcome.UNCHANGED;
    }

    /**
     * Turns parts of retro off, and every other on, and stores the choice. When that changes
     * anything it applies the {@code wynntils_config} settings again while retro is active, which
     * puts back those of a part now off, and starts a resource reload when a retro pack is loaded;
     * with none the next reload reads the setting. Render thread only.
     *
     * @param off the parts to turn off
     * @return what happened to the resources; {@link Outcome#LATCHED} when retro is on but stopped,
     *     with no reload queued
     */
    public static Outcome setPartsOff(Set<RetroPart> off) {
        Set<RetroPart> on = RetroPart.allBut(off);
        boolean changed = !on.equals(partsOn());
        VetsConfig.setString(VetsConfigKeys.RETRO_PARTS_OFF, RetroPart.formatOff(off));
        synchronized (RetroModeManager.class) {
            partsOn = on;
        }
        if (changed && isActive()) WynntilsConfigOverrides.apply();
        Outcome outcome =
                partsOutcome(
                        changed,
                        isEnabled(),
                        latchReason() != null,
                        RetroPackInjector.isRetroLoaded(),
                        RetroPackInjector.isWynncraftLoaded());
        if (outcome == Outcome.RELOADING) {
            Minecraft mc = McUtils.mc();
            mc.execute(mc::reloadResourcePacks);
        }
        return outcome;
    }

    /**
     * At start-up, while retro is on, starts what retro downloads that is missing
     * ({@link #startDownloads}). Nothing is downloaded while retro is off, so a player who never
     * turns it on downloads nothing. Render thread only; it never throws.
     */
    public static void startUp() {
        try {
            if (isActive()) startDownloads();
        } catch (RuntimeException | LinkageError e) {
            VetsLogger.warn("Retro: could not start its downloads", e);
        }
    }

    /**
     * Starts what retro downloads that is missing: the old clients' files ({@link OldClientFetch}),
     * once per change to their rules, and the main menu's panorama
     * ({@link HostedPanorama#OLD_DETLAS}). The panorama never reloads and nothing waits for it,
     * since it shows only on the main menu: the retro pack takes it in at its next generation.
     * Render thread only.
     *
     * @return whether the old clients' fetch started, so the reload follows it
     *     ({@link #oldClientsFetched})
     */
    private static boolean startDownloads() {
        PanoramaDownloads.start(HostedPanorama.OLD_DETLAS);
        Minecraft mc = McUtils.mc();
        return OldClientFetch.start(
                manifest(),
                mc.getVanillaPackResources().fullResources(),
                result -> mc.execute(() -> oldClientsFetched(mc, result)));
    }

    /**
     * Ends a fetch of the old clients' files: queues a reload if {@link #reloadAfterFetch} says
     * so, and while retro is on says in chat how it went (dropped when there is no player yet, as
     * at start-up). Render thread only.
     */
    private static void oldClientsFetched(Minecraft mc, OldClientFetch.Result result) {
        boolean reload =
                reloadAfterFetch(
                        result.wrote(),
                        isActive(),
                        RetroPackInjector.isWynncraftLoaded(),
                        RetroPackInjector.isRetroLoaded());
        if (reload) mc.reloadResourcePacks();
        if (isActive()) {
            ChatUtils.sendLocalMessage(
                    RetroCommands.fetchedLine(result.wrote(), result.complete(), reload));
        }
    }

    /**
     * Whether a fetch of the old clients' files ending calls for a reload: while retro is on and
     * not stopped, with a Wynncraft pack loaded, when it wrote files the loaded retro pack lacks,
     * or when no retro pack is loaded yet ({@link #setEnabled} left the reload to it). It never
     * reloads a stopped retro.
     *
     * @param wrote whether the fetch wrote any client's files
     * @param active whether retro is on and not stopped
     * @param wynncraftLoaded whether a Wynncraft pack is loaded
     * @param retroLoaded whether a retro pack is loaded
     * @return whether to queue a reload
     */
    // Package-private for unit tests. See RetroModeManagerTest.
    static boolean reloadAfterFetch(
            boolean wrote, boolean active, boolean wynncraftLoaded, boolean retroLoaded) {
        return active && wynncraftLoaded && (wrote || !retroLoaded);
    }

    /**
     * What storing new parts does about the resources.
     *
     * @param changed whether the parts that are on change
     * @param enabled whether retro is on
     * @param latched whether a failure has stopped retro until the game restarts
     * @param retroLoaded whether a retro pack is loaded
     * @param wynncraftLoaded whether a Wynncraft pack is loaded
     * @return the outcome; {@link Outcome#RELOADING} means a reload must be queued
     */
    // Package-private for unit tests. See RetroModeManagerTest.
    static Outcome partsOutcome(
            boolean changed,
            boolean enabled,
            boolean latched,
            boolean retroLoaded,
            boolean wynncraftLoaded) {
        if (enabled && latched) return Outcome.LATCHED;
        if (changed && retroLoaded) return Outcome.RELOADING;
        if (enabled && !wynncraftLoaded) return Outcome.NO_WYNNCRAFT_PACK;
        return Outcome.UNCHANGED;
    }

    // ── Reported by the retro pack ──────────────────────────────────────

    /**
     * A resource reload is starting: whatever was drawn is about to be replaced.
     *
     * @return the reload's number, for {@link #packWentLive(int)}
     */
    public static synchronized int reloadStarted() {
        packLive = false;
        return ++reloads;
    }

    /**
     * A reload that included a retro pack with files in it has finished. Ignored when another
     * reload has started since.
     *
     * @param reload the number {@link #reloadStarted()} gave it
     */
    public static synchronized void packWentLive(int reload) {
        if (reload == reloads) packLive = true;
    }

    /** Keeps a finished generation's report for {@link #lastReport()}. */
    public static void generated(RetroReport report) {
        lastReport = report;
    }

    /**
     * Stops retro for the rest of the session. The first call logs a warning with the cause, hands
     * the putting back of retro's Wynntils settings to the render thread and tells the player in
     * chat; later calls keep the first reason and only log at debug. Safe from any thread: the chat
     * line is handed to the render thread too, and dropped when there is no player yet. A
     * {@link LinkageError}, which means a Wynntils this vetsmod does not know, switches
     * {@link Subsystem#RETRO} off instead, which tells the player.
     *
     * @param reason why, as a clause such as {@code "the retro pack failed to build"}
     * @param cause the failure
     */
    public static void latch(String reason, Throwable cause) {
        synchronized (RetroModeManager.class) {
            if (latchReason != null) {
                VetsLogger.debug("Retro textures already stopped; also: {}", reason, cause);
                return;
            }
            latchReason = reason;
        }
        VetsLogger.warn("Retro textures stopped until the game restarts: {}", reason, cause);
        restoreWynntilsSettings();
        if (cause instanceof LinkageError) {
            // Told with whatever else this Wynntils broke, and kept until there is a player.
            Subsystem.RETRO.fail(cause);
            return;
        }
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Retro textures stopped until the game restarts: "
                                        + reason
                                        + ". Wynncraft's textures are showing.")
                        .withStyle(ChatFormatting.RED));
    }

    /**
     * Hands {@link WynntilsConfigOverrides#restore} to the render thread. Before the client can
     * take it, {@link WynntilsConfigOverrides}' start-up step does the same, seeing retro stopped.
     */
    private static void restoreWynntilsSettings() {
        try {
            McUtils.mc().execute(WynntilsConfigOverrides::restore);
        } catch (RuntimeException | LinkageError e) {
            VetsLogger.debug("Retro: its Wynntils settings wait for the start-up step", e);
        }
    }

    // Test-only: resets the session state, the latch included, so it doesn't leak across tests.
    static synchronized void clearForTesting() {
        packLive = false;
        reloads = 0;
        latchReason = null;
        lastReport = null;
        partsOn = null;
    }

    // Test-only: stands in for the setting, which cannot be read outside the game.
    static synchronized void setPartsOnForTesting(Set<RetroPart> on) {
        partsOn = on;
    }
}
