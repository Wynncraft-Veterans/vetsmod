package org.wynnvets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Fails the build on a hook that could run off Wynncraft, or while vetsmod is turned off. vetsmod
 * does nothing on any other server, so nothing another server sends can reach its code, and
 * nothing at all while it is off. Its mixins and Fabric callbacks run everywhere, and Wynntils'
 * events, though they fire only on Wynncraft, reach it while it is off, so each must ask
 * {@code ServerConnectionListener.enabledOnWynncraft()}.
 *
 * <p>It reads source text. A mixin needs one call per injector, and a class that registers a
 * Fabric callback or subscribes to Wynntils' events needs one call. The exempt lists name the
 * classes that ask elsewhere or have nothing to ask, each with its reason, and an entry that is no
 * longer needed fails too.</p>
 */
class WynncraftGateTripwireTest {

    private static final Path CLIENT = Path.of("src/client/java/org/wynnvets");

    /** A call or a method reference; {@code onWynncraft} and {@code isLiveOnWynncraft} are not. */
    private static final Pattern GATE = Pattern.compile("\\benabledOnWynncraft\\b");

    private static final Pattern INJECTOR =
            Pattern.compile("@(Inject|Redirect|Modify[A-Za-z]+|Wrap[A-Za-z]+)\\(|@Overwrite\\b");

    private static final Pattern FABRIC_CALLBACK =
            Pattern.compile(
                    "\\b\\w+(Events|Callback)\\.[A-Z_]+\\s*\\.register\\("
                            + "|HudElementRegistry\\.");

    private static final Pattern SUBSCRIBER = Pattern.compile("@SubscribeEvent\\b");

    private static final Set<String> EXEMPT_MIXINS =
            Set.of(
                    // GuildChatDispatcher.intercept asks.
                    "GuildChatCommandMixin.java",
                    // Draws the main menu, which no server reaches; ExtrasPanorama asks
                    // VetsmodSwitch.
                    "PanoramaRendererMixin.java",
                    // RetroModeManager.isLiveOnWynncraft asks, in the class each calls.
                    "RetroContainerBackgroundMixin.java",
                    "RetroEffectsInInventoryMixin.java",
                    "RetroHoveredSlotMixin.java",
                    "RetroSlotWidgetMixin.java",
                    "RetroItemModelResolverMixin.java",
                    // RetroPackInjector asks RetroModeManager.isActive, which asks VetsmodSwitch;
                    // a reload also runs at the main menu.
                    "RetroResourceReloadMixin.java");

    private static final Set<String> EXEMPT_CALLBACKS =
            Set.of(
                    // Read AnniAggressiveTicker's flag, which asks.
                    "AggressiveAlertDispatcher.java",
                    "AnniZoneLineRenderer.java",
                    "GhostsPromptHandler.java",
                    // Works on vetsmod's command trees, which only a Wynncraft login gets.
                    "CommandCompletionSync.java",
                    // Puts Wynntils' settings back, wherever the player is, and changes them only
                    // while RetroModeManager.isActive, which asks VetsmodSwitch.
                    "WynntilsConfigOverrides.java");

    private static final Set<String> EXEMPT_SUBSCRIBERS =
            Set.of(
                    // Act only in a DistributeRuns run, which only /wv starts, and which
                    // ServerConnectionListener.stop ends.
                    "GuildLogWalker.java",
                    "GuildManageOpener.java",
                    "MemberSlotPresser.java",
                    "MembersListSearcher.java",
                    "MembersListWalker.java",
                    // Draw only while a retro pack is live, and while vetsmod is off no reload
                    // gets one (RetroModeManager.isActive).
                    "RetroContainerTitleListener.java",
                    "RetroSlotIconListener.java",
                    "RetroSlotListener.java",
                    // Draws through RetroHud.drawsRetro, which asks; the rest reads the bar.
                    "RetroActionBarListener.java");

    @Test
    void everyMixinInjectorAsksForWynncraft() throws IOException {
        check(CLIENT.resolve("mixin"), INJECTOR, EXEMPT_MIXINS, true);
    }

    @Test
    void everyFabricCallbackAsksForWynncraft() throws IOException {
        check(CLIENT, FABRIC_CALLBACK, EXEMPT_CALLBACKS, false);
    }

    @Test
    void everyWynntilsSubscriberAsksForWynncraft() throws IOException {
        check(CLIENT, SUBSCRIBER, EXEMPT_SUBSCRIBERS, false);
    }

    private static void check(Path root, Pattern hook, Set<String> exempt, boolean perHook)
            throws IOException {
        List<String> ungated = new ArrayList<>();
        Set<String> unused = new TreeSet<>(exempt);
        for (Path file : SourceTree.javaFiles(root)) {
            String code = withoutComments(Files.readString(file, StandardCharsets.UTF_8));
            long hooks = hook.matcher(code).results().count();
            long needed = perHook ? hooks : Math.min(hooks, 1);
            if (GATE.matcher(code).results().count() >= needed) continue;
            String name = file.getFileName().toString();
            if (!unused.remove(name)) ungated.add(file.toString());
        }
        assertEquals(List.of(), ungated, "ask ServerConnectionListener.enabledOnWynncraft()");
        assertEquals(Set.of(), unused, "exempt but gated, or gone");
    }

    private static String withoutComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
    }
}
