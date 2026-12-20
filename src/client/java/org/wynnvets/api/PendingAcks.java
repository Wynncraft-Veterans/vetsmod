package org.wynnvets.api;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * The callbacks waiting for the reply to a frame sent with a request id ({@code req}), in send
 * order. temporary-server echoes the id in its reply (its {@code v1_protocol.md} §1.3); against a
 * server that does not, {@link InboundAckRouter} answers the eldest staff-action entry instead
 * ({@link #pollEldestStaff()}).
 *
 * <p>Thread-safe. Each callback is answered once, because every path that answers one first removes
 * its entry here and only the path that got the entry calls it, outside the lock
 * ({@link V1ApiManager#answer}).</p>
 */
final class PendingAcks {

    /** What a frame asks for, which sets how long its ack is waited for. */
    enum Kind {
        /** {@code caution_check}, {@code check_membership}: one dazebot read. */
        READ(15_000L),
        /** {@code caution_add}, {@code warn_add}, {@code eject_add}: a preflight and a commit,
         *  each a dazebot call, behind any frame the server is still answering on the socket.
         *  {@code laurels_set}: a store write, behind a name lookup. {@code sudoku_submit}: one
         *  dazebot call. */
        COMMIT(45_000L),
        /** A waitlist, queue or honourary chat line. Never answered by the eldest-first pairing. */
        RELAY(15_000L);

        final long timeoutMs;

        Kind(long timeoutMs) {
            this.timeoutMs = timeoutMs;
        }
    }

    /** One callback waiting for its ack. {@code generation} is the {@link WsClient#generation()}
     *  its frame was sent on, so a lost socket fails its own entries. {@code echoed} means it was
     *  registered while the server echoed ids, so its deadline holds even if that changes. */
    record Entry(
            String req,
            Consumer<JsonObject> callback,
            long generation,
            Kind kind,
            boolean echoed) {}

    private static final String REQ_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    private static final int REQ_LENGTH = 8;

    private final LinkedHashMap<String, Entry> byReq = new LinkedHashMap<>();

    /** A fresh random request id. */
    static String newReq() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        StringBuilder req = new StringBuilder(REQ_LENGTH);
        for (int i = 0; i < REQ_LENGTH; i++) {
            req.append(REQ_CHARS.charAt(random.nextInt(REQ_CHARS.length())));
        }
        return req.toString();
    }

    static Kind kindFor(String frameType) {
        return "caution_check".equals(frameType) || "check_membership".equals(frameType)
                ? Kind.READ
                : Kind.COMMIT;
    }

    /** {@link #register(Consumer, long, Kind, boolean)} against a server that echoes no ids. */
    // Package-private for unit tests. See PendingAcksTest and InboundAckRouterTest.
    synchronized String register(Consumer<JsonObject> callback, long generation, Kind kind) {
        return register(callback, generation, kind, false);
    }

    /** Registers {@code callback} under a fresh request id and returns the id. See {@link Entry}
     *  for the other arguments. */
    synchronized String register(
            Consumer<JsonObject> callback, long generation, Kind kind, boolean echoed) {
        String req;
        do {
            req = newReq();
        } while (byReq.containsKey(req));
        byReq.put(req, new Entry(req, callback, generation, kind, echoed));
        return req;
    }

    /** Removes and returns the entry under {@code req} if its deadline may be enforced: the server
     *  echoed ids when it was registered, or does now ({@code echoNow}). Otherwise the entry stays,
     *  since without ids its late ack would be paired with the next caller's, and the result is
     *  {@code null}, as it is when another path has taken the entry. */
    synchronized Entry expire(String req, boolean echoNow) {
        Entry entry = byReq.get(req);
        if (entry == null || !(entry.echoed() || echoNow)) {
            return null;
        }
        return byReq.remove(req);
    }

    /** Removes and returns the entry registered under {@code req}, or {@code null} if it was
     *  never registered or another path has already taken it. */
    synchronized Entry complete(String req) {
        return byReq.remove(req);
    }

    /** Removes and returns the eldest entry that is not a {@link Kind#RELAY relay}, or
     *  {@code null} if there is none. Only for a server that does not echo {@code req}. */
    synchronized Entry pollEldestStaff() {
        Iterator<Entry> it = byReq.values().iterator();
        while (it.hasNext()) {
            Entry entry = it.next();
            if (entry.kind() != Kind.RELAY) {
                it.remove();
                return entry;
            }
        }
        return null;
    }

    /** Whether a staff-action entry, one that is not a {@link Kind#RELAY relay}, is waiting. */
    synchronized boolean hasStaff() {
        for (Entry entry : byReq.values()) {
            if (entry.kind() != Kind.RELAY) {
                return true;
            }
        }
        return false;
    }

    /** Removes and returns, eldest first, every entry sent on the socket of {@code lostGeneration}
     *  or an earlier one. An entry can carry an older number than the socket it really went out on;
     *  that fails it early, which costs a needless "outcome unknown", never a wrong ack. */
    synchronized List<Entry> failGeneration(long lostGeneration) {
        List<Entry> failed = new ArrayList<>();
        Iterator<Entry> it = byReq.values().iterator();
        while (it.hasNext()) {
            Entry entry = it.next();
            if (entry.generation() <= lostGeneration) {
                failed.add(entry);
                it.remove();
            }
        }
        return failed;
    }

    // Package-private for unit tests. See PendingAcksTest.
    synchronized boolean isEmpty() {
        return byReq.isEmpty();
    }

    // Package-private for unit tests. See PendingAcksTest.
    synchronized int size() {
        return byReq.size();
    }

    /** Removes and returns every entry, eldest first. */
    synchronized List<Entry> drainAll() {
        List<Entry> all = new ArrayList<>(byReq.values());
        byReq.clear();
        return all;
    }
}
