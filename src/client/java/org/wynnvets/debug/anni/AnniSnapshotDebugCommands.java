package org.wynnvets.debug.anni;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.wynntils.utils.mc.McUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.debug.dump.DumpFiles;
import org.wynnvets.fetcher.polling.AnniSnapshotPoller;
import org.wynnvets.mwe.anni.network.AnniQueryClient;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;
import org.wynnvets.mwe.anni.state.AnniWindows;

/**
 * The {@code snapshot}, {@code guess}, {@code external} and {@code time} handlers of
 * {@code /wv debug tree anni}: they put a snapshot into {@link AnniSnapshotCache} by hand, write
 * the cached one to disk, and pull a real one.
 *
 * <p>Injecting, and {@code time}, hold {@code AnniSnapshotPoller}'s scheduled pull
 * ({@code setDebugHold}) until {@code snapshot clear}, {@code snapshot refresh}, {@code guess} or
 * debug mode off releases it. Any other pull that returns a snapshot, the one after a reconnect for
 * instance, still replaces an injected one.</p>
 *
 * <p>Every handler opens with {@code AnniDebugCommands.requireDebug}. Initialising this class
 * resolves the game directory ({@link #SNAPSHOTS_DIR}). That happens at a handler's first run or
 * the first tab completion of a dump file, not when the command tree is built.</p>
 */
final class AnniSnapshotDebugCommands {

    // serializeNulls keeps the nulls the wire format carries, so a dump can be compared by eye
    // with vets-anni's own /api/internal/anni-player/{uuid} answer. Loading works either way: an
    // absent field and a null read the same.
    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().serializeNulls().create();

    /** The dump kind, which names the folder. */
    private static final String SNAPSHOTS_KIND = "anni";

    /** {@code vetsmod/dumps/anni} ({@link org.wynnvets.debug.dump.DumpFiles DumpFiles}), created
     *  on the first dump. */
    // Package-private for SUGGEST_DUMP_FILES, which lists it for tab completion.
    static final Path SNAPSHOTS_DIR = DumpFiles.folder(SNAPSHOTS_KIND);

    private static final DateTimeFormatter DUMP_TS =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    /** Classpath folder of the bundled fixtures. */
    private static final String PRESET_CLASSPATH_PREFIX = "/assets/vetsmod/anni_test_snapshots/";

    private AnniSnapshotDebugCommands() {}

    // ─────────────────────────── snapshot inject / dump / clear / refresh

    /** {@code snapshot inject <json>}: injects the rest of the line. */
    static int snapshotInject(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;
        String raw = StringArgumentType.getString(ctx, "json");
        return parseAndInject(raw, "inline");
    }

    /** {@code snapshot inject file <name>}: injects a dump from {@link #SNAPSHOTS_DIR}, with or
     *  without {@code .json} in the name. */
    static int snapshotInjectFile(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;

        String name = StringArgumentType.getString(ctx, "name");
        if (name.endsWith(".json")) {
            name = name.substring(0, name.length() - ".json".length());
        }
        Path target = SNAPSHOTS_DIR.resolve(name + ".json");
        if (!Files.isRegularFile(target)) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni snapshot inject file: not found: " + target)
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        String raw;
        try {
            raw = Files.readString(target);
        } catch (IOException e) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni snapshot inject file: read failed: " + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        return parseAndInject(raw, "file:" + name);
    }

    /** {@code snapshot inject preset <name>}: injects a bundled fixture.
     *
     *  <p>A preset's name says who it is for, so a successful inject also sets the renderer's
     *  external override, replacing any earlier one: {@code external…} forces the external render,
     *  {@code member…} the vets render, and any other name goes back to the real check. A later
     *  {@code external} command wins.</p> */
    static int snapshotInjectPreset(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;

        String name = StringArgumentType.getString(ctx, "name");
        if (name.endsWith(".json")) {
            name = name.substring(0, name.length() - ".json".length());
        }
        String resourcePath = PRESET_CLASSPATH_PREFIX + name + ".json";
        String raw;
        try (InputStream in = AnniDebugCommands.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                ChatUtils.sendLocalMessage(
                        Component.literal(
                                        "anni snapshot inject preset: unknown preset '"
                                                + name
                                                + "'")
                                .withStyle(ChatFormatting.RED));
                return 0;
            }
            raw = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni snapshot inject preset: read failed: " + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        int result = parseAndInject(raw, "preset:" + name);
        if (result == 1) {
            // See the Javadoc.
            String lower = name.toLowerCase(Locale.ROOT);
            Boolean override;
            String reason;
            if (lower.startsWith("external")) {
                override = Boolean.TRUE;
                reason = "external-tier preset";
            } else if (lower.startsWith("member")) {
                override = Boolean.FALSE;
                reason = "vets-tier preset";
            } else {
                override = null;
                reason = "no tier hint in preset name";
            }
            org.wynnvets.mwe.anni.render.AnniCommandRenderer.setExternalOverride(override);
            String summary =
                    override == null
                            ? "auto (rank signals)"
                            : ("forced " + (override ? "external" : "vets"));
            ChatUtils.sendLocalMessage(
                    Component.literal("(external override → " + summary + " - " + reason + ")")
                            .withStyle(ChatFormatting.DARK_GRAY));
        }
        return result;
    }

    /** Substitutes the {@code NOW} tokens, parses {@code raw}, stores the snapshot and holds the
     *  poller. Reports to chat, and returns 1 on success and 0 on a parse error. {@code source}
     *  names the path in the message: "inline", "file:foo" or "preset:foo". */
    private static int parseAndInject(String raw, String source) {
        String resolved;
        try {
            resolved = substituteNowTokens(raw);
        } catch (NumberFormatException e) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "anni snapshot inject ("
                                            + source
                                            + "): bad NOW token: "
                                            + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        JsonObject json;
        try {
            json = JsonParser.parseString(resolved).getAsJsonObject();
        } catch (JsonSyntaxException | IllegalStateException e) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "anni snapshot inject ("
                                            + source
                                            + "): invalid JSON: "
                                            + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        AnniSnapshot snapshot;
        try {
            snapshot = AnniSnapshot.fromJson(json);
        } catch (Exception e) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "anni snapshot inject ("
                                            + source
                                            + "): parse failed: "
                                            + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        AnniSnapshotCache.update(snapshot);
        AnniSnapshotPoller.setDebugHold(true);
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "anni snapshot injected from "
                                        + source
                                        + " (schema_version="
                                        + snapshot.schemaVersion()
                                        + ", mc_uuid="
                                        + (snapshot.mcUuid() != null ? snapshot.mcUuid() : "<null>")
                                        + ")")
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** Replaces every quoted {@code "{NOW}"} or {@code "{NOW±<n>(h|m|s)}"} with epoch seconds, as
     *  a bare number, so that a fixture keeps its distance from the present however old it is. */
    static String substituteNowTokens(String raw) {
        long now = java.time.Instant.now().getEpochSecond();
        java.util.regex.Matcher m = NOW_TOKEN.matcher(raw);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String sign = m.group(1);
            String amount = m.group(2);
            String unit = m.group(3);
            long delta = 0L;
            if (amount != null) {
                double v = Double.parseDouble(amount);
                long perUnit;
                switch (unit) {
                    case "h":
                        perUnit = 3600L;
                        break;
                    case "m":
                        perUnit = 60L;
                        break;
                    case "s":
                        perUnit = 1L;
                        break;
                    default:
                        perUnit = 1L;
                        break;
                }
                delta = (long) (v * perUnit);
                if ("-".equals(sign)) delta = -delta;
            }
            m.appendReplacement(
                    out, java.util.regex.Matcher.quoteReplacement(Long.toString(now + delta)));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** {@code "{NOW}"} or {@code "{NOW+76h}"} or {@code "{NOW-1.5m}"}.
     *  The whole token (including the JSON quotes) is consumed so the
     *  replacement leaves a bare number. */
    private static final java.util.regex.Pattern NOW_TOKEN =
            java.util.regex.Pattern.compile("\"\\{NOW(?:([+\\-])(\\d+(?:\\.\\d+)?)([hms]))?\\}\"");

    /** {@code snapshot dump}: writes the cached snapshot, real or injected, to
     *  {@code snapshot-<yyyyMMdd-HHmmss>.json} in {@link #SNAPSHOTS_DIR}, the time in UTC. A
     *  second dump within the same second overwrites the first. */
    static int snapshotDump(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;

        AnniSnapshot snapshot = AnniSnapshotCache.latest();
        if (snapshot == null) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni snapshot dump: cache is empty")
                            .withStyle(ChatFormatting.YELLOW));
            return 0;
        }
        String name = "snapshot-" + DUMP_TS.format(Instant.now()) + ".json";
        Path target;
        try {
            target = DumpFiles.write(SNAPSHOTS_KIND, name, GSON.toJson(snapshot));
        } catch (IOException e) {
            ChatUtils.sendLocalMessage(
                    Component.literal("anni snapshot dump: write failed: " + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        ChatUtils.sendLocalMessage(
                Component.literal("anni snapshot dumped to " + target)
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** {@code snapshot clear}: empties the cache, to test the surfaces without a snapshot.
     *
     *  <p>It stays empty until the next pull or push. The server pushes only what changed since
     *  its own last push, so clearing this side doesn't bring one; {@code snapshot refresh}
     *  does.</p> */
    static int snapshotClear(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;
        AnniSnapshotCache.update(null);
        AnniSnapshotPoller.setDebugHold(false);
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "anni snapshot cleared (cache is null; "
                                        + "run `/wv debug tree anni snapshot refresh` to re-pull)")
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** {@code snapshot refresh}: pulls the real snapshot, the way to undo an inject. If the pull
     *  returns nothing, the injected snapshot stays, and the failure line doesn't say so.
     *
     *  <p>The reply arrives on the WebSocket reader thread, or at the deadline on the JDK's delay
     *  scheduler, so the result is reported from the client thread.</p> */
    static int snapshotRefresh(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;

        ChatUtils.sendLocalMessage(
                Component.literal("anni snapshot refreshing… (anni_query in flight)")
                        .withStyle(ChatFormatting.GRAY));

        AnniSnapshotPoller.setDebugHold(false);
        AnniQueryClient.query()
                .thenAccept(
                        snapshot -> {
                            McUtils.mc()
                                    .execute(
                                            () -> {
                                                if (snapshot == null) {
                                                    // The query client gives null for every cause:
                                                    // socket down, no snapshot for this player,
                                                    // unparseable, or the deadline passed.
                                                    ChatUtils.sendLocalMessage(
                                                            Component.literal(
                                                                            "anni snapshot refresh: no snapshot returned "
                                                                                    + "(WS down, player unknown to vets-anni, or timeout)")
                                                                    .withStyle(
                                                                            ChatFormatting.YELLOW));
                                                    return;
                                                }
                                                ChatUtils.sendLocalMessage(
                                                        Component.literal(
                                                                        "anni snapshot refreshed (mc_uuid="
                                                                                + (snapshot.mcUuid()
                                                                                                != null
                                                                                        ? snapshot
                                                                                                .mcUuid()
                                                                                        : "<null>")
                                                                                + ", schema_version="
                                                                                + snapshot
                                                                                        .schemaVersion()
                                                                                + ")")
                                                                .withStyle(ChatFormatting.GREEN));
                                            });
                        });
        return 1;
    }

    // ───────────── guess (snapshot peek; a successful pull replaces the cache)

    /** {@code guess}: pulls a fresh snapshot and prints its stamp or prediction in one line, to
     *  compare with what fishbot's {@code \guess} says. If the pull returns nothing, prints the
     *  cached one, marked stale. temporary-server may itself have answered from its cache, which
     *  this line can't tell. */
    static int guess(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;

        ChatUtils.sendLocalMessage(
                Component.literal("anni guess: querying fishbot prediction…")
                        .withStyle(ChatFormatting.GRAY));

        AnniSnapshotPoller.setDebugHold(false);
        AnniQueryClient.query()
                .thenAccept(
                        snapshot -> {
                            McUtils.mc()
                                    .execute(
                                            () -> {
                                                if (snapshot == null) {
                                                    AnniSnapshot stale = AnniSnapshotCache.latest();
                                                    if (stale != null) {
                                                        ChatUtils.sendLocalMessage(
                                                                Component.literal(
                                                                                "anni guess (stale cache - pull failed): ")
                                                                        .withStyle(
                                                                                ChatFormatting
                                                                                        .YELLOW)
                                                                        .append(
                                                                                formatGuess(
                                                                                        stale)));
                                                    } else {
                                                        ChatUtils.sendLocalMessage(
                                                                Component.literal(
                                                                                "anni guess: no snapshot returned")
                                                                        .withStyle(
                                                                                ChatFormatting
                                                                                        .RED));
                                                    }
                                                    return;
                                                }
                                                ChatUtils.sendLocalMessage(
                                                        Component.literal("anni guess: ")
                                                                .withStyle(ChatFormatting.GRAY)
                                                                .append(formatGuess(snapshot)));
                                            });
                        });
        return 1;
    }

    /** The snapshot's event in one line: the announced stamp with a countdown, or the
     *  prediction. */
    private static net.minecraft.network.chat.MutableComponent formatGuess(AnniSnapshot snapshot) {
        AnniSnapshot.Event event = snapshot.event();
        if (event == null) {
            return Component.literal("no AnniEvent on file (vets-anni has no anchor)")
                    .withStyle(ChatFormatting.GRAY);
        }
        long now = java.time.Instant.now().getEpochSecond();
        Long stamp = event.stampEpoch();
        if (event.announced() && stamp != null && stamp > now) {
            long delta = stamp - now;
            String when =
                    java.time.format.DateTimeFormatter.ofPattern("MMM d '@'HH:mm")
                            .withZone(java.time.ZoneId.systemDefault())
                            .format(java.time.Instant.ofEpochSecond(stamp));
            long hours = Math.round(delta / 3600.0);
            return Component.literal("announced ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(hours + "h from now").withStyle(ChatFormatting.WHITE))
                    .append(
                            Component.literal(" (" + when + ")")
                                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        AnniSnapshot.Prediction prediction = event.prediction();
        if (prediction == null || prediction.medianEpoch() == null) {
            return Component.literal("not announced; no prediction available")
                    .withStyle(ChatFormatting.GRAY);
        }
        long median = prediction.medianEpoch();
        long delta = median - now;
        long absHours = Math.round(Math.abs(delta) / 3600.0);
        String qualifier = delta <= 0 ? " overdue " : " from now ";
        String when =
                java.time.format.DateTimeFormatter.ofPattern("MMM d '@'HH:mm")
                        .withZone(java.time.ZoneId.systemDefault())
                        .format(java.time.Instant.ofEpochSecond(median));
        // The same ± as AnniCommandRenderer.predictionLine, which says why.
        double sigma = prediction.windowHours() / Math.sqrt(12.0);
        long sigmaRounded = Math.round(sigma);
        String sigmaStr = sigmaRounded < 1 ? Math.round(sigma * 60) + "min" : sigmaRounded + "h";
        return Component.literal("not announced; predicted ")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal(absHours + "h").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(qualifier).withStyle(ChatFormatting.GOLD))
                .append(
                        Component.literal("| ")
                                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal(when).withStyle(ChatFormatting.YELLOW))
                .append(
                        Component.literal(" ±~" + sigmaStr)
                                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    // ────────────────────────────── external override (rendering only)

    /** {@code external <auto|true|false>}: overrides the renderer's {@code isExternal}, so a
     *  developer in the guild can see the external render. Not persisted. */
    static int externalSet(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;
        String mode = StringArgumentType.getString(ctx, "mode").toLowerCase(Locale.ROOT);
        Boolean override;
        switch (mode) {
            case "auto":
                override = null;
                break;
            case "true":
                override = Boolean.TRUE;
                break;
            case "false":
                override = Boolean.FALSE;
                break;
            default:
                ChatUtils.sendLocalMessage(
                        Component.literal("anni external: mode must be auto|true|false")
                                .withStyle(ChatFormatting.RED));
                return 0;
        }
        org.wynnvets.mwe.anni.render.AnniCommandRenderer.setExternalOverride(override);
        String summary =
                override == null
                        ? "auto (use rank signals)"
                        : ("forced " + (override ? "external" : "vets"));
        ChatUtils.sendLocalMessage(
                Component.literal("anni external override: " + summary)
                        .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    // ──────────────────────── time (mutate the cached snapshot's stamp)

    /** {@code time <seconds>}: moves the cached snapshot's stamp to {@code seconds} from now, to
     *  carry an injected preset across the render branches without a new fixture. Goes through
     *  JSON, because {@link AnniSnapshot} is immutable.
     *
     *  <p>Positive: {@code announced=true}, and the prediction is cleared. Zero or negative, down
     *  to {@code -}{@link AnniWindows#HOT_WINDOW_AFTER_SECONDS}: a past stamp with
     *  {@code announced=false}, as vets-anni sends during the fight. Below that: a null stamp and
     *  {@code announced=false}. The last two keep the prediction.</p> */
    static int timeSet(CommandContext<FabricClientCommandSource> ctx) {
        int gate = AnniDebugCommands.requireDebug(ctx);
        if (gate == 0) return 0;

        String secondsArg = StringArgumentType.getString(ctx, "seconds");
        long secondsFromNow;
        try {
            secondsFromNow = Long.parseLong(secondsArg);
        } catch (NumberFormatException e) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "anni time: expected integer seconds, got '" + secondsArg + "'")
                            .withStyle(ChatFormatting.RED));
            return 0;
        }

        AnniSnapshot current = AnniSnapshotCache.latest();
        if (current == null) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "anni time: no snapshot in cache "
                                            + "(inject one first with "
                                            + "`/wv debug tree anni snapshot inject preset …`)")
                            .withStyle(ChatFormatting.YELLOW));
            return 0;
        }

        JsonObject json;
        try {
            json = JsonParser.parseString(GSON.toJson(current)).getAsJsonObject();
        } catch (Exception e) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "anni time: failed to serialise current snapshot: "
                                            + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }

        long newStamp = java.time.Instant.now().getEpochSecond() + secondsFromNow;
        JsonObject event =
                (json.has("event") && !json.get("event").isJsonNull())
                        ? json.getAsJsonObject("event")
                        : new JsonObject();
        // vets-anni sends a past stamp until the hot window closes, so mirror that.
        boolean pastStamp = secondsFromNow <= 0 && AnniWindows.inHotWindow(secondsFromNow);
        if (secondsFromNow > 0) {
            event.addProperty("stamp_epoch", newStamp);
            event.addProperty("announced", true);
            event.add("prediction", com.google.gson.JsonNull.INSTANCE);
        } else {
            if (pastStamp) {
                event.addProperty("stamp_epoch", newStamp);
            } else {
                event.add("stamp_epoch", com.google.gson.JsonNull.INSTANCE);
            }
            event.addProperty("announced", false);
            // Leave prediction alone — caller might want to see the
            // not-announced render with whatever prediction was there.
        }
        if (!json.has("event") || json.get("event").isJsonNull()) {
            json.add("event", event);
        }

        AnniSnapshot updated;
        try {
            updated = AnniSnapshot.fromJson(json);
        } catch (Exception e) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "anni time: failed to deserialise mutated snapshot: "
                                            + e.getMessage())
                            .withStyle(ChatFormatting.RED));
            return 0;
        }
        AnniSnapshotCache.update(updated);
        AnniSnapshotPoller.setDebugHold(true);
        String summary =
                secondsFromNow > 0
                        ? ("stamp_epoch=NOW+"
                                + secondsFromNow
                                + "s (epoch="
                                + newStamp
                                + ", announced)")
                        : pastStamp
                                ? ("stamp_epoch=NOW"
                                        + secondsFromNow
                                        + "s (epoch="
                                        + newStamp
                                        + ", started, announced=false)")
                                : ("stamp_epoch=null, announced=false");
        ChatUtils.sendLocalMessage(
                Component.literal("anni time: " + summary).withStyle(ChatFormatting.GREEN));
        return 1;
    }
}
