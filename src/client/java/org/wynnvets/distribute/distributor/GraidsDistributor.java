package org.wynnvets.distribute.distributor;

import com.wynntils.core.components.Managers;
import com.wynntils.core.text.StyledText;
import com.wynntils.models.items.items.gui.GuildLogItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.distribute.opener.GuildManageOpener;
import org.wynnvets.distribute.recipients.NameResolver;
import org.wynnvets.distribute.recipients.NoAspectsFilter;
import org.wynnvets.distribute.walker.GuildLogWalker;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.PlayerNames;

/**
 * {@code /wv distribute @graids <resource> <count>}: reads the guild log, counts the guild raids
 * each member took part in across its window (Wynncraft keeps roughly the 100 newest entries), and
 * spreads {@code <count>} rewards in proportion.
 *
 * <p>{@link GuildLogWalker} collects the log while Wynntils turns its pages. If Wynntils' Custom
 * Guild Log Screen feature is off, or did not wrap the log once it opened, nothing would turn
 * them, so the run is refused rather than counting the first page alone.</p>
 *
 * <p>A graid entry reads
 * {@code "<u1>, <u2>, <u3>, and <u4> <raid name> and claimed <rewards>"}, and no other kind of
 * entry contains {@code "and claimed"}. Every word in one that has the shape of a username
 * ({@link PlayerNames#USERNAME}) is looked up in {@link NameResolver#extractNameIndex}, which
 * holds both current and legacy names, so an entry written before a rename still counts. Words that
 * name no member miss the index.</p>
 *
 * <p>A member's share is {@code floor(frequency * count / total participations)}, and what the
 * flooring leaves over goes out as +1 to random participants. A member left at zero is not
 * visited.</p>
 */
public final class GraidsDistributor {

    /** Substring filter that singles out graid-completion entries. */
    private static final String GRAID_MARKER = "and claimed";

    private static final Random RNG = new Random();

    private GraidsDistributor() {}

    /** The command's entry point: the run finishes when this head does. */
    public static void dispatch(int count, MemberSlotPresser.Resource resource) {
        dispatch(count, resource, DistributeRuns::finished);
    }

    /**
     * As the two-argument form, but runs {@code onComplete} when this head is done, whether or not
     * it found anybody to send to, so {@link SplitDistributor} can chain its phases. A refused or
     * stopped run ends without it ({@code vetsmod_distribute.md} §7).
     */
    public static void dispatch(
            int count, MemberSlotPresser.Resource resource, Runnable onComplete) {
        // A refusal, not an empty pool: onComplete does not run, so under
        // @split, whose first phase this is, nothing is sent at all.
        if (!GuildLogWalker.wynntilsLogScreenEnabled()) {
            DistributeRuns.refuse(
                    "Graid-based distribution requires a Wynntils feature that is currently"
                            + " disabled (Custom Guild Log Screen).");
            return;
        }
        // beginWalk gets the unfiltered index too, to tell a pool of only opted-out
        // members from a failed read. The 0-tick delay is a hop to the tick thread:
        // the futures usually complete on an HTTP one.
        int generation = DistributeRuns.generation();
        CompletableFuture<String> guild = NameResolver.fetchGuild();
        guild.thenApply(NameResolver::extractNameIndex)
                .thenAcceptBoth(
                        NoAspectsFilter.fetchExcludedLegacyNames(
                                resource.gatedByNoAspects(), guild),
                        (index, exclude) ->
                                Managers.TickScheduler.scheduleLater(
                                        DistributeRuns.fenced(
                                                generation,
                                                () ->
                                                        beginWalk(
                                                                index,
                                                                exclude,
                                                                count,
                                                                resource,
                                                                onComplete)),
                                        0));
    }

    /** The index without the opted-out members, under either of their names; {@code index} itself
     *  when nobody opted out. */
    // Package-private for unit tests. See GraidsDistributorTest.
    static Map<String, String> filterIndex(Map<String, String> index, Set<String> excludeNames) {
        if (excludeNames.isEmpty()) return index;
        Map<String, String> out = new HashMap<>(index.size());
        for (Map.Entry<String, String> e : index.entrySet()) {
            if (!excludeNames.contains(e.getValue())) {
                out.put(e.getKey(), e.getValue());
            }
        }
        return out;
    }

    private static void beginWalk(
            Map<String, String> fullIndex,
            Set<String> excludeNames,
            int count,
            MemberSlotPresser.Resource resource,
            Runnable onComplete) {
        if (fullIndex.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Could not read guild roster from wapi - try again.")
                            .withStyle(ChatFormatting.YELLOW));
            if (onComplete != null) onComplete.run();
            return;
        }
        Map<String, String> nameIndex = filterIndex(fullIndex, excludeNames);
        if (nameIndex.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "All eligible recipients have opted out of receiving aspects.")
                            .withStyle(ChatFormatting.YELLOW));
            if (onComplete != null) onComplete.run();
            return;
        }
        ChatUtils.sendLocalMessage(
                Component.literal("Reading guild log…").withStyle(ChatFormatting.GRAY));

        GuildLogWalker.armWalk(
                entries -> onLogReady(entries, fullIndex, nameIndex, count, resource, onComplete));
        GuildManageOpener.openGuildLog();
    }

    private static void onLogReady(
            List<GuildLogItem> entries,
            Map<String, String> fullIndex,
            Map<String, String> nameIndex,
            int count,
            MemberSlotPresser.Resource resource,
            Runnable onComplete) {
        Map<String, Integer> freq = countGraidFrequencies(entries, nameIndex);
        VetsLogger.debug(
                "GraidsDistributor: scanned {} log entries, {} distinct graid participants",
                entries.size(),
                freq.size());

        if (freq.isEmpty()) {
            // If the unfiltered index finds graids, they were all opted-out members'.
            // With nothing excluded the indexes are one map, so the recount is empty.
            boolean allOptedOut = !countGraidFrequencies(entries, fullIndex).isEmpty();
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    allOptedOut
                                            ? "All eligible recipients have opted out of"
                                                    + " receiving aspects."
                                            : "No graid completions found in the log window.")
                            .withStyle(ChatFormatting.YELLOW));
            if (onComplete != null) onComplete.run();
            return;
        }

        Deque<DistributionQueue.Distribution> queue = buildDistribution(freq, count);
        if (queue.isEmpty()) {
            // Defensive: with a participant and a count of at least 1, somebody
            // always gets a share.
            if (onComplete != null) onComplete.run();
            return;
        }

        int totalParticipations = freq.values().stream().mapToInt(Integer::intValue).sum();
        ChatUtils.sendLocalMessage(
                Component.literal(
                                "Distributing "
                                        + count
                                        + "x "
                                        + resource.displayName()
                                        + " proportionally to "
                                        + freq.size()
                                        + " graid participants ("
                                        + totalParticipations
                                        + " total participations)…")
                        .withStyle(ChatFormatting.AQUA));

        DistributionQueue.processNext(queue, resource, onComplete, "GraidsDistributor", false);
        GuildManageOpener.openManageMembers();
    }

    /**
     * How many graid entries mention each member, keyed by legacy name. An entry counts once for a
     * member however often it names them.
     */
    private static Map<String, Integer> countGraidFrequencies(
            List<GuildLogItem> entries, Map<String, String> nameIndex) {
        Map<String, Integer> freq = new HashMap<>();
        for (GuildLogItem entry : entries) {
            String body = joinLore(entry);
            if (!body.contains(GRAID_MARKER)) continue;

            Set<String> namesInEntry = new HashSet<>();
            Matcher m = PlayerNames.USERNAME.matcher(body);
            while (m.find()) {
                String legacy = nameIndex.get(m.group().toLowerCase(Locale.ROOT));
                if (legacy != null) {
                    namesInEntry.add(legacy);
                }
            }
            for (String name : namesInEntry) {
                freq.merge(name, 1, Integer::sum);
            }
        }
        return freq;
    }

    /**
     * Splits {@code count} in proportion to {@code freq}: each participant gets the floored share,
     * then as many random participants as the flooring left over get one more each.
     */
    // Package-private for unit tests. See GraidsDistributorTest.
    static Deque<DistributionQueue.Distribution> buildDistribution(
            Map<String, Integer> freq, int count) {
        int totalParticipations = 0;
        for (int f : freq.values()) totalParticipations += f;
        if (totalParticipations <= 0) return new ArrayDeque<>();

        // Highest frequency first, then alphabetical. Doesn't affect the totals;
        // it keeps the visit order, and so the chat output, predictable.
        List<Map.Entry<String, Integer>> participants = new ArrayList<>(freq.entrySet());
        participants.sort(
                (a, b) -> {
                    int c = Integer.compare(b.getValue(), a.getValue());
                    return c != 0 ? c : a.getKey().compareToIgnoreCase(b.getKey());
                });

        Map<String, Integer> shares = new HashMap<>();
        int flooredTotal = 0;
        for (Map.Entry<String, Integer> e : participants) {
            int share = (e.getValue() * count) / totalParticipations;
            shares.put(e.getKey(), share);
            flooredTotal += share;
        }
        int remainder = count - flooredTotal;

        if (remainder > 0) {
            List<String> bonusPool = new ArrayList<>(shares.keySet());
            Collections.shuffle(bonusPool, RNG);
            for (int i = 0; i < remainder && i < bonusPool.size(); i++) {
                shares.merge(bonusPool.get(i), 1, Integer::sum);
            }
        }

        Deque<DistributionQueue.Distribution> queue = new ArrayDeque<>();
        for (Map.Entry<String, Integer> e : participants) {
            int s = shares.getOrDefault(e.getKey(), 0);
            if (s > 0) queue.add(new DistributionQueue.Distribution(e.getKey(), s));
        }
        return queue;
    }

    private static String joinLore(GuildLogItem entry) {
        StringBuilder sb = new StringBuilder();
        for (StyledText line : entry.getLogInfo()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(line.getStringWithoutFormatting());
        }
        return sb.toString();
    }
}
