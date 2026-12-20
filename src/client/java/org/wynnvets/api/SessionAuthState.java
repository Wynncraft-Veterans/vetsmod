package org.wynnvets.api;

/**
 * What the inbound socket's auth exchange has said so far. {@link InboundAckRouter} writes it, and
 * code outside this package reads the staff half through {@link V1ApiManager#isConfirmedStaff()}
 * and {@link V1ApiManager#confirmedStaffRank()}. The tier, and whether this session has verified,
 * belong to {@link org.wynnvets.guild.UnlockManager UnlockManager}.
 */
final class SessionAuthState {

    private SessionAuthState() {}

    /** Whether an auth frame is waiting for its ack. While it is set, an error ack with no request
     *  id and no staff-action shape is read as an auth failure. An auth success does not need it:
     *  its {@code tier} key marks it. */
    static volatile boolean expectingAuthAck = false;

    /** Whether the server confirmed this user as staff in its latest auth ack. An auth failure and
     *  {@link V1ApiManager#disconnect()} clear it. */
    static volatile boolean confirmedStaff = false;

    /** The confirmed staff member's guild rank ({@code strategist}, {@code chief} or
     *  {@code owner}), empty when {@link #confirmedStaff} is false. */
    static volatile String confirmedStaffRank = "";
}
