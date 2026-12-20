package org.wynnvets.debug.anni;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

/**
 * Tab-completion providers of the {@code /wv debug tree anni} harness. Each offers the candidates
 * that start with what has been typed, ignoring case.
 *
 * <p>Initialising this class only builds its fields, so it is safe at tree build.</p>
 */
final class AnniDebugSuggestions {

    /** Names (no extension) of the bundled presets, for completion only: any file under
     *  {@link AnniSnapshotDebugCommands#PRESET_CLASSPATH_PREFIX} loads. Kept in step with that
     *  folder by hand, since a jar's resources can't easily be listed. */
    private static final String[] PRESETS = {
        "empty",
        "external_no_anni",
        "member_announced",
        "member_in_party",
        "member_no_anni",
        "member_no_anni_fill",
        "member_no_anni_unregistered",
    };

    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_MODES =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String mode : new String[] {"silent", "passive", "aggressive"}) {
                    if (mode.startsWith(partial)) {
                        builder.suggest(mode);
                    }
                }
                return builder.buildFuture();
            };

    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_ZONE_ACTIONS =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String action : new String[] {"enter", "exit"}) {
                    if (action.startsWith(partial)) {
                        builder.suggest(action);
                    }
                }
                return builder.buildFuture();
            };

    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_DUMP_FILES =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                if (!Files.isDirectory(AnniSnapshotDebugCommands.SNAPSHOTS_DIR)) {
                    return builder.buildFuture();
                }
                try (Stream<Path> stream = Files.list(AnniSnapshotDebugCommands.SNAPSHOTS_DIR)) {
                    stream.filter(p -> p.getFileName().toString().endsWith(".json"))
                            .map(
                                    p -> {
                                        String n = p.getFileName().toString();
                                        return n.substring(0, n.length() - ".json".length());
                                    })
                            .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(partial))
                            .sorted()
                            .forEach(builder::suggest);
                } catch (IOException ignored) {
                    // Fall through with whatever we've collected so far.
                }
                return builder.buildFuture();
            };

    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_PRESETS =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String name : PRESETS) {
                    if (name.startsWith(partial)) {
                        builder.suggest(name);
                    }
                }
                return builder.buildFuture();
            };

    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_EXTERNAL_MODES =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String m : new String[] {"auto", "true", "false"}) {
                    if (m.startsWith(partial)) {
                        builder.suggest(m);
                    }
                }
                return builder.buildFuture();
            };

    /** Offsets that reach the imminent, far-out and not-announced render branches. */
    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_TIME_OFFSETS =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String s :
                        new String[] {
                            "60", // 1m
                            "120", // 2m  — these two are inside the boss bar's T-5m countdown
                            "600", // 10m
                            "1800", // 30m
                            "3600", // 1h
                            "7200", // 2h  — boundary between far-out and imminent
                            "28800", // 8h  — realistic announced-anni offset
                            "43200", // 12h — max real announce window
                            "-60", // just started: past stamp, announced=false
                        }) {
                    if (s.startsWith(partial)) {
                        builder.suggest(s);
                    }
                }
                return builder.buildFuture();
            };

    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_FLASH_FIELDS =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String field : new String[] {"role", "world", "party", "rsvp"}) {
                    if (field.startsWith(partial)) {
                        builder.suggest(field);
                    }
                }
                return builder.buildFuture();
            };

    /** Role codes for {@code registry set}: those of
     *  {@link org.wynnvets.mwe.anni.outline.AnniOutlinePalette#chatFormattingForRole
     *  AnniOutlinePalette} (without {@code HEAL}, its alias for {@code HEALER}), and
     *  {@code other} for the other-vets-party tier. The argument accepts any word. */
    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_REGISTRY_ROLES =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String role :
                        new String[] {
                            "PRIMARY", // red    (§c) — the canonical "red highlight + red nametag"
                            "SECONDARY", // yellow (§e)
                            "TERTIARY", // purple (§d)
                            "TANK", // aqua   (§b)
                            "HEALER", // green  (§a)
                            "FILL", // white  (§f)
                            "other", // grey   (§7) — OTHER_VETS_PARTY tier
                        }) {
                    if (role.toLowerCase(Locale.ROOT).startsWith(partial)) {
                        builder.suggest(role);
                    }
                }
                return builder.buildFuture();
            };

    /** The fields {@link org.wynnvets.mwe.anni.aggressive.AggressiveAlertDispatcher#forceAlert
     *  AggressiveAlertDispatcher#forceAlert} accepts. */
    static final SuggestionProvider<FabricClientCommandSource> SUGGEST_ALERT_FIELDS =
            (ctx, builder) -> {
                String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
                for (String field :
                        new String[] {"role", "world", "party", "rsvp", "zone", "world_ready"}) {
                    if (field.startsWith(partial)) {
                        builder.suggest(field);
                    }
                }
                return builder.buildFuture();
            };

    private AnniDebugSuggestions() {}
}
