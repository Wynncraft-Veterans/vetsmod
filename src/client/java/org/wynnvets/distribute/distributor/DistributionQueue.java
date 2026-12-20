package org.wynnvets.distribute.distributor;

import java.util.Deque;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.distribute.DistributeRuns;
import org.wynnvets.distribute.MembersGui;
import org.wynnvets.distribute.walker.MembersListSearcher;
import org.wynnvets.logging.VetsLogger;

/**
 * The send loop shared by the three multi-recipient heads, {@link RandomDistributor},
 * {@link ObjectivesDistributor} and {@link GraidsDistributor}. A head decides <em>who</em> is owed
 * <em>how many</em>; this class drains the resulting queue, one recipient per {@link #processNext}
 * call, and closes the Members menu when it runs dry.
 *
 * <p>Each pop arms the searcher for one recipient and fires the presser on the tile it finds. The
 * next pop runs from the send's completion and from the searcher's not-found callback alike, so a
 * member who cannot be found costs one queue entry, not the run. A lost Members menu does end the
 * run, at the next pop.</p>
 *
 * <p>Nothing is resolved here: queued names must already be the ones the Members GUI tiles show
 * ({@link org.wynnvets.distribute.recipients.NameResolver NameResolver}).</p>
 *
 * <p>Two things stay with the heads because they differ: whether the first pop comes before or
 * after the menu opens ({@code menuOpen} on {@link #processNext}), and whether finding nobody to
 * send to closes the menu. Only {@link ObjectivesDistributor} does that, its walk having left the
 * Members menu open.</p>
 */
final class DistributionQueue {

    /** One queued recipient and how many of the resource they are owed. */
    // Package-private because the three heads build their queues from it, not only for tests.
    record Distribution(String legacyName, int count) {}

    private DistributionQueue() {}

    /**
     * Sends to the first recipient in {@code queue}, then calls itself again when that send or its
     * search ends. On an empty queue it finishes instead: a green line, the Members menu closed,
     * then {@code onComplete}.
     *
     * @param queue drained in place
     * @param resource the resource to send
     * @param onComplete run once the queue has drained, but never if the run stops; may be
     *     {@code null}
     * @param logTag prefix for this run's debug lines: the calling head's class name, so
     *     {@code @split}'s phases can be told apart
     * @param menuOpen whether the Members menu should already be open, in which case a missing one
     *     stops the run. {@code false} only for a first pop made before its head opens the menu
     *     ({@code @random}, {@code @graids}); the searcher then ignores a Members menu that is
     *     already open, since the new one is about to replace it
     */
    static void processNext(
            Deque<Distribution> queue,
            MemberSlotPresser.Resource resource,
            Runnable onComplete,
            String logTag,
            boolean menuOpen) {
        if (menuOpen && MembersGui.currentByTitle() == null) {
            VetsLogger.debug(
                    "{}: Members menu gone with {} recipients left, stopping",
                    logTag,
                    queue.size());
            DistributeRuns.stop("the Members menu is not open");
            return;
        }
        if (queue.isEmpty()) {
            ChatUtils.sendLocalMessage(
                    Component.literal("Distribution complete.").withStyle(ChatFormatting.GREEN));
            MembersGui.closeIfOpen();
            if (onComplete != null) onComplete.run();
            return;
        }
        Distribution d = queue.poll();
        VetsLogger.debug(
                "{}: queue popped [{}] (count={}), {} left",
                logTag,
                d.legacyName(),
                d.count(),
                queue.size());

        MembersListSearcher.armSearch(
                d.legacyName(),
                slot ->
                        MemberSlotPresser.fire(
                                slot,
                                resource,
                                d.count(),
                                d.legacyName(),
                                () -> processNext(queue, resource, onComplete, logTag, true)),
                () -> processNext(queue, resource, onComplete, logTag, true),
                menuOpen);
    }
}
