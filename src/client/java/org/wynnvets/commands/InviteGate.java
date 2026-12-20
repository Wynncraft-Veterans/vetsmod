package org.wynnvets.commands;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wynntils.utils.mc.McUtils;
import java.net.HttpURLConnection;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.wynnvets.api.WynnCraftApi;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.chat.dispatcher.GuildChatDispatcher;
import org.wynnvets.datamodels.MembershipSnapshot;
import org.wynnvets.datamodels.User;
import org.wynnvets.fetcher.lookup.FailureReason;
import org.wynnvets.fetcher.lookup.LookupResult;
import org.wynnvets.fetcher.lookup.PlayerLookup;
import org.wynnvets.fetcher.lookup.providers.VetsSnapshotProvider;
import org.wynnvets.guild.GuildStateManager;
import org.wynnvets.guild.SessionAuthWarning;
import org.wynnvets.util.HttpClients;
import org.wynnvets.util.Json;

/**
 * Checks a target before a Returners member's {@code /gu invite} or {@code /guild invite} goes out.
 *
 * <p><b>Non-staff</b> are refused a target who is blocklisted, joined Wynncraft in 2020 or later,
 * or has no readable join date, always with the same {@link #GENERIC_REJECTION} line, so the
 * refusal doesn't say which. They never learn more than that from temporary-server either: it gives
 * them only a verdict ({@link MembershipSnapshot#getMayInvite()}), and only to an authenticated
 * session of tier {@code member}, so {@link #entryVerdict} stops anyone else first. When the
 * open slots are needed for the waitlist, they are asked to send the target there.</p>
 *
 * <p><b>Staff</b>, by {@link GuildStateManager#isConfirmedStaff()}, see the exact reason and an
 * {@code [Invite anyway]} button, and skip the slot check.</p>
 *
 * <p>The gate fails open when nothing could be looked up: if no provider of {@link PlayerLookup}
 * answers for the name, or Wynncraft gives no profile for it, the invite goes out with a yellow
 * warning. The blocklist still applies in the second case, to staff too and with no button. It
 * fails closed on a name that doesn't exist, and when temporary-server gives no snapshot.</p>
 */
public final class InviteGate {

    private static final HttpClient HTTP_CLIENT = HttpClients.standard();

    /** A player who joined Wynncraft on or after this date is not a veteran. */
    private static final LocalDate VET_JOIN_CUTOFF = LocalDate.of(2020, 1, 1);

    /** Every non-staff refusal, whichever check failed, so it does not reveal the blocklist. */
    private static final String GENERIC_REJECTION =
            "This user is not eligible to join the guild, ask a Steward.";

    /**
     * Shown to a non-staff player whom temporary-server will not answer, with nothing pending that
     * could change it. {@link SessionAuthWarning#withDiscordLink} adds the link.
     */
    private static final String UNAUTHENTICATED =
            "Unable to handle /gu invite: vetsmod is running unauthenticated."
                    + " For more details, use ~vetsmod in #bot-commands on vetscord.";

    /**
     * Shown to a non-staff player whose key, or member tier, may still be confirmed. The same line
     * as {@code /wv list world}'s.
     */
    private static final String STILL_CHECKING =
            "We are still checking your permissions, please retry in a moment.";

    /** What {@link #entryVerdict} decides before any lookup. */
    // Package-private for unit tests. See InviteGateTest.
    enum EntryVerdict {
        PROCEED,
        STILL_CHECKING,
        UNAUTHENTICATED
    }

    private InviteGate() {}

    /**
     * Runs the gate for {@code target}, then sends {@code /gu invite}, or says in chat why not.
     * Returns at once; the lookups run in the background.
     */
    public static void checkInvite(String target) {
        if (target == null || target.isBlank()) return;
        boolean isStaff = GuildStateManager.isConfirmedStaff();
        switch (entryVerdict(
                isStaff,
                GuildStateManager.isAuthenticatedThisSession(),
                GuildStateManager.hasStoredAuthKey(),
                GuildStateManager.isStoredKeyRejected(),
                GuildStateManager.isAuthTierMember(),
                GuildStateManager.isReturnersReauthDue())) {
            case STILL_CHECKING -> {
                renderNotice(STILL_CHECKING);
                return;
            }
            case UNAUTHENTICATED -> {
                renderUnauthenticated();
                return;
            }
            case PROCEED -> {}
        }

        PlayerLookup.resolve(target)
                .thenAccept(
                        lookup -> {
                            if (lookup.isSuccess()) {
                                gatherAndDecide(target, lookup, isStaff);
                                return;
                            }
                            if (lookup.failureReason() == FailureReason.PLAYER_NOT_FOUND) {
                                renderError(
                                        "Unable to find a player named '"
                                                + target
                                                + "', check spelling?");
                                return;
                            }
                            // Every source was down or rate-limited. The player most likely
                            // exists, so let the server decide.
                            failOpenInvite(target);
                        });
    }

    /**
     * Sends {@code /gu invite <target>} with none of these checks: {@code /wv invite-force}, and
     * this class's own allowed invites. It goes out through
     * {@link GuildChatDispatcher#sendCommandBypassed}, so it doesn't come back to
     * {@link #checkInvite}.
     */
    public static void forceDispatch(String target) {
        GuildChatDispatcher.sendCommandBypassed("gu invite " + target);
    }

    // ── Async fan-out + decision ────────────────────────────────────────

    private static void gatherAndDecide(String target, LookupResult lookup, boolean isStaff) {
        UUID uuid = lookup.uuid();
        String canonical = lookup.canonicalName() != null ? lookup.canonicalName() : target;

        // The lookup may already hold the profile or the snapshot, if their provider answered it.
        CompletableFuture<User> wynnFuture =
                lookup.wynnProfile() != null
                        ? CompletableFuture.completedFuture(lookup.wynnProfile())
                        : fetchWynnProfile(uuid);

        CompletableFuture<MembershipSnapshot> snapFuture =
                lookup.vetsSnapshot() != null
                        ? CompletableFuture.completedFuture(lookup.vetsSnapshot())
                        : VetsSnapshotProvider.requestSnapshot(canonical);

        // Staff skip the slot-pressure check entirely, so no roster fetch.
        CompletableFuture<GuildSnapshot> guildFuture =
                isStaff ? CompletableFuture.completedFuture(null) : fetchReturnersSnapshot();

        CompletableFuture.allOf(wynnFuture, snapFuture, guildFuture)
                .thenAccept(
                        _ignore -> {
                            User wynn = wynnFuture.join();
                            MembershipSnapshot snap = snapFuture.join();
                            GuildSnapshot guildSnap = guildFuture.join();
                            McUtils.mc()
                                    .execute(
                                            () ->
                                                    decide(
                                                            target, canonical, wynn, snap,
                                                            guildSnap, isStaff));
                        });
    }

    private static void decide(
            String typed,
            String canonicalName,
            User wynn,
            MembershipSnapshot snap,
            GuildSnapshot guildSnap,
            boolean isStaff) {

        String displayName =
                (wynn != null && wynn.getUsername() != null) ? wynn.getUsername() : canonicalName;

        // temporary-server gave no usable answer, so the blocklist can't be checked.
        if (!snapshotUsable(snap, isStaff)) {
            renderError(
                    "Could not get enough info on '"
                            + displayName
                            + "' to determine if they meet vets' recruitment criteria"
                            + " (API down?). Invite cancelled."
                            + (isStaff ? " Use /wv invite-force to override." : ""));
            return;
        }
        // Another provider knew the name but Wynncraft didn't answer for it, so the join date
        // can't be checked.
        if (wynn == null) {
            if (snap.blocksInvite()) {
                renderError(
                        isStaff
                                ? "'"
                                        + displayName
                                        + "' does not appear to meet vets' recruitment criteria."
                                        + " Please ask a steward."
                                : GENERIC_REJECTION);
                return;
            }
            ChatUtils.sendLocalMessage(
                    Component.literal(
                                    "Profiles seem to be unreachable, unable to verify '"
                                            + displayName
                                            + "'."
                                            + (NameMismatch.differs(typed, displayName)
                                                    ? ""
                                                    : " Dispatching /gu invite anyway."))
                            .withStyle(ChatFormatting.YELLOW));
            dispatchChecked(typed, displayName);
            return;
        }

        boolean blocked = snap.blocksInvite();

        // The player can hide the join date. That counts as not verified: staff get a warning,
        // non-staff are refused.
        String firstJoinText = wynn.getFirstJoinDate();
        LocalDate firstJoin = null;
        if (firstJoinText != null) {
            try {
                firstJoin = LocalDate.parse(firstJoinText);
            } catch (RuntimeException ignored) {
                firstJoin = null;
            }
        }
        boolean tooRecent = firstJoin != null && !firstJoin.isBefore(VET_JOIN_CUTOFF);
        boolean joinHidden = firstJoin == null;

        if (blocked || tooRecent || joinHidden) {
            if (isStaff) {
                renderStaffWarning(
                        typed, displayName, blocked, snap, tooRecent, joinHidden, firstJoin);
            } else {
                // Non-staff get the generic line regardless of which check failed.
                ChatUtils.sendLocalMessage(
                        Component.literal(GENERIC_REJECTION).withStyle(ChatFormatting.RED));
            }
            return;
        }

        // Slot-pressure check (non-staff only).
        if (!isStaff && guildSnap != null) {
            int waitlistCount = snap.getWaitlistCount();
            int openSlots = getMaxGuildMembers(guildSnap.level()) - guildSnap.total();
            if (waitlistCount > 0 && openSlots <= waitlistCount + 1) {
                ChatUtils.sendLocalMessage(
                        Component.literal(
                                        "The guild has more waitlisted users ("
                                                + waitlistCount
                                                + ") than open slots. "
                                                + "Please ask "
                                                + displayName
                                                + " to join the waitlist instead of inviting them directly.")
                                .withStyle(ChatFormatting.YELLOW));
                return;
            }
        }

        dispatchChecked(typed, displayName);
    }

    /** Invites the player the checks were about, if theirs is the name that was typed. */
    private static void dispatchChecked(String typed, String checked) {
        if (NameMismatch.differs(typed, checked)) {
            NameMismatch.ask(typed, checked, "gu invite " + checked, "Nothing was sent.");
        } else {
            forceDispatch(checked);
        }
    }

    /** Sends the invite unchecked, with a yellow warning, when no lookup provider answered. */
    private static void failOpenInvite(String target) {
        McUtils.mc()
                .execute(
                        () -> {
                            ChatUtils.sendLocalMessage(
                                    Component.literal(
                                                    "The APIs seem to be down, unable to verify '"
                                                            + target
                                                            + "'. Dispatching /gu invite anyway.")
                                            .withStyle(ChatFormatting.YELLOW));
                            forceDispatch(target);
                        });
    }

    // ── Render helpers ──────────────────────────────────────────────────

    /**
     * Whether a Returners member's invite may go on to the lookup, or which line they get instead.
     *
     * <p>Confirmed staff and an authenticated member proceed. Anyone else waits
     * ({@link #STILL_CHECKING}) while a stored key has not been rejected, or, when authenticated
     * under another tier, while {@code reauthDue} says the re-auth after joining Returners is in
     * progress ({@link GuildStateManager#isReturnersReauthDue()}). Otherwise they need a key.</p>
     */
    // Package-private for unit tests. See InviteGateTest.
    static EntryVerdict entryVerdict(
            boolean confirmedStaff,
            boolean authenticated,
            boolean hasStoredKey,
            boolean keyRejected,
            boolean memberTier,
            boolean reauthDue) {
        if (confirmedStaff) return EntryVerdict.PROCEED;
        if (!authenticated) {
            return keyStillChecking(hasStoredKey, keyRejected)
                    ? EntryVerdict.STILL_CHECKING
                    : EntryVerdict.UNAUTHENTICATED;
        }
        if (memberTier) return EntryVerdict.PROCEED;
        return reauthDue ? EntryVerdict.STILL_CHECKING : EntryVerdict.UNAUTHENTICATED;
    }

    /** Whether a stored key may still be confirmed: no auth ack has rejected it. */
    // Package-private for unit tests. See InviteGateTest.
    static boolean keyStillChecking(boolean hasStoredKey, boolean keyRejected) {
        return hasStoredKey && !keyRejected;
    }

    /**
     * Whether the snapshot can decide. Staff need the full one, which carries the Discord blob; a
     * member's invite verdict never does.
     */
    // Package-private for unit tests. See InviteGateTest.
    static boolean snapshotUsable(MembershipSnapshot snap, boolean isStaff) {
        return snap != null && (!isStaff || snap.getDiscord() != null);
    }

    private static void renderNotice(String msg) {
        McUtils.mc()
                .execute(
                        () ->
                                ChatUtils.sendLocalMessage(
                                        Component.literal(msg).withStyle(ChatFormatting.YELLOW)));
    }

    private static void renderUnauthenticated() {
        McUtils.mc()
                .execute(
                        () ->
                                ChatUtils.sendLocalMessage(
                                        SessionAuthWarning.withDiscordLink(
                                                UNAUTHENTICATED, ChatFormatting.RED)));
    }

    private static void renderError(String msg) {
        McUtils.mc()
                .execute(
                        () ->
                                ChatUtils.sendLocalMessage(
                                        Component.literal(msg).withStyle(ChatFormatting.RED)));
    }

    private static void renderStaffWarning(
            String typed,
            String canonicalName,
            boolean blocked,
            MembershipSnapshot snap,
            boolean tooRecent,
            boolean joinHidden,
            LocalDate firstJoin) {

        MutableComponent header =
                Component.literal("⚠ ")
                        .setStyle(Style.EMPTY.withColor(ChatFormatting.GOLD))
                        .append(
                                Component.literal(canonicalName)
                                        .setStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)));

        if (blocked) {
            String reason = snap.getBlocklistReason();
            if (reason == null || reason.isEmpty()) reason = "(no reason on file)";
            header.append(
                            Component.literal(" is on the dazebot blocklist: ")
                                    .setStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)))
                    .append(
                            Component.literal("\"" + reason + "\"")
                                    .setStyle(
                                            Style.EMPTY
                                                    .withColor(ChatFormatting.RED)
                                                    .withItalic(true)));
        } else if (tooRecent) {
            header.append(
                            Component.literal(" joined Wynncraft ")
                                    .setStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)))
                    .append(
                            Component.literal(firstJoin.toString())
                                    .setStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)))
                    .append(
                            Component.literal(" - not a vet (cutoff " + VET_JOIN_CUTOFF + ").")
                                    .setStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)));
        } else if (joinHidden) {
            header.append(
                            Component.literal(" has a privacy-hidden Wynncraft profile - ")
                                    .setStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)))
                    .append(
                            Component.literal("cannot verify they're a vet.")
                                    .setStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)));
        }
        ChatUtils.sendLocalMessage(header);

        String force = "/wv invite-force " + canonicalName;
        MutableComponent button =
                ChatUtils.clickSuggest(
                        "[Invite anyway]",
                        force,
                        "Bypass the vetsmod check and dispatch /gu invite "
                                + canonicalName
                                + " directly.",
                        ChatFormatting.GREEN);
        // One click is enough only for the name that was typed.
        if (!NameMismatch.differs(typed, canonicalName)) {
            button.withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(force)));
        }
        ChatUtils.sendLocalMessage(
                Component.literal("  ")
                        .setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY))
                        .append(button));
    }

    // ── Fetch helpers ───────────────────────────────────────────────────

    private static CompletableFuture<User> fetchWynnProfile(UUID uuid) {
        HttpRequest req =
                HttpRequest.newBuilder()
                        .uri(WynnCraftApi.playerInfo(uuid))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
        return HTTP_CLIENT
                .sendAsync(req, HttpClients.text())
                .thenApply(
                        resp ->
                                resp.statusCode() == HttpURLConnection.HTTP_OK
                                        ? Json.GSON.fromJson(resp.body(), User.class)
                                        : null)
                .exceptionally(e -> null);
    }

    private static CompletableFuture<GuildSnapshot> fetchReturnersSnapshot() {
        HttpRequest req =
                HttpRequest.newBuilder()
                        .uri(WynnCraftApi.guildInfo("Returners"))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();
        return HTTP_CLIENT
                .sendAsync(req, HttpClients.text())
                .thenApply(
                        resp -> {
                            if (resp.statusCode() != HttpURLConnection.HTTP_OK) return null;
                            try {
                                JsonElement payload =
                                        Json.GSON.fromJson(resp.body(), JsonElement.class);
                                if (payload == null || !payload.isJsonObject()) return null;
                                JsonObject obj = payload.getAsJsonObject();
                                JsonElement members = obj.get("members");
                                JsonElement levelEl = obj.get("level");
                                if (members == null || !members.isJsonObject()) return null;
                                if (levelEl == null || !levelEl.isJsonPrimitive()) return null;
                                JsonElement total = members.getAsJsonObject().get("total");
                                if (total == null || !total.isJsonPrimitive()) return null;
                                return new GuildSnapshot(total.getAsInt(), levelEl.getAsInt());
                            } catch (Exception e) {
                                return null;
                            }
                        })
                .exceptionally(e -> null);
    }

    private record GuildSnapshot(int total, int level) {}

    // Wynncraft V3 /guild exposes level but not the slot cap. Table mirrors Wynnpool's
    // getMaxGuildMembers (github.com/AiverAiva/Wynnpool apps/web/src/lib/guildUtils.ts).
    private static int getMaxGuildMembers(int level) {
        if (level == 1) return 4;
        if (level <= 5) return 8;
        if (level <= 14) return 16;
        if (level <= 23) return 26;
        if (level <= 32) return 38;
        if (level <= 41) return 48;
        if (level <= 53) return 60;
        if (level <= 65) return 72;
        if (level <= 74) return 80;
        if (level <= 80) return 86;
        if (level <= 86) return 92;
        if (level <= 92) return 98;
        if (level <= 95) return 102;
        if (level <= 98) return 106;
        if (level <= 100) return 110;
        if (level <= 103) return 114;
        if (level <= 106) return 118;
        if (level <= 109) return 122;
        if (level <= 112) return 126;
        if (level <= 115) return 130;
        if (level <= 118) return 140;
        if (level >= 119) return 150;
        return 0;
    }
}
