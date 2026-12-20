package org.wynnvets.mwe.anni.outline;

import com.wynntils.utils.colors.CustomColor;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Username → tier and colour, for the highlight overlay. Rebuilt from every snapshot that reaches
 * {@link AnniSnapshotCache}:
 * <ul>
 *   <li>{@code board.party.members} → {@link Tier#OWN_PARTY}, in their role's colour.</li>
 *   <li>the rest of {@code event.all_parties} (schema v2) → {@link Tier#OTHER_VETS_PARTY}, light
 *       grey {@code §7}.</li>
 * </ul>
 *
 * <p>Anyone else is an outsider and has no entry: the readers apply the outsider look (no outline,
 * dark-grey nametag) themselves when {@link #getEntry} returns {@code null}. The local player has
 * no entry either.</p>
 *
 * <p>Keyed by lower-cased username, not UUID: every reader looks a player up by name.</p>
 *
 * <p>Thread-safety: a rebuild runs on whichever thread called {@link AnniSnapshotCache#update};
 * reads come from the client tick and the render path. A rebuild clears the map and then refills
 * it, so a reader can briefly see it empty or partly filled. The next tick or frame corrects
 * that.</p>
 */
public final class AnniOutlineRegistry {

    /** Per-snapshot tier classification. Drives colour and nametag style
     *  selection at the consumer side. */
    public enum Tier {
        /** Member of the local player's own anni party. Role-coloured. */
        OWN_PARTY,
        /** Member of any other vets-anni party. Light grey, role-agnostic. */
        OTHER_VETS_PARTY,
    }

    /** Immutable per-entry record. */
    public static final class Entry {
        private final Tier tier;
        private final String role;
        private final CustomColor outlineColor;
        private final ChatFormatting nametagFormatting;

        Entry(Tier tier, String role, CustomColor outlineColor, ChatFormatting nametagFormatting) {
            this.tier = tier;
            this.role = role;
            this.outlineColor = outlineColor;
            this.nametagFormatting = nametagFormatting;
        }

        public Tier tier() {
            return tier;
        }

        /** Role code as it appears in the snapshot
         *  ({@code TANK}/{@code HEALER}/{@code FILL}/...); {@code null}
         *  for {@link Tier#OTHER_VETS_PARTY} entries. */
        public String role() {
            return role;
        }

        public CustomColor outlineColor() {
            return outlineColor;
        }

        /** The colour {@link org.wynnvets.mixin.client.NametagMixin NametagMixin} gives the
         *  nametag. Same colour as {@link #outlineColor()}. */
        public ChatFormatting nametagFormatting() {
            return nametagFormatting;
        }
    }

    /** Lowercase-username → entry. */
    private static final Map<String, Entry> entries = new ConcurrentHashMap<>();

    private static volatile boolean registered = false;

    private AnniOutlineRegistry() {}

    /** Subscribes the rebuild to the snapshot cache. Idempotent. */
    public static void register() {
        if (registered) return;
        registered = true;
        AnniSnapshotCache.addListener(AnniOutlineRegistry::rebuildFrom);
        rebuildFrom(AnniSnapshotCache.latest());
        VetsLogger.debug("AnniOutlineRegistry registered");
    }

    /** Look up a player by their {@link com.mojang.authlib.GameProfile}
     *  name. {@code null} means an outsider, or the local player. */
    public static Entry getEntry(String username) {
        if (username == null) return null;
        return entries.get(username.toLowerCase(Locale.ROOT));
    }

    /** Number of entries currently registered. Diagnostic only. */
    public static int size() {
        return entries.size();
    }

    /** Drops every entry, for {@code /wv debug tree anni registry clearall}. The next snapshot
     *  fills the registry again. */
    public static void clearAll() {
        entries.clear();
    }

    // ── Rebuild path ────────────────────────────────────────────────────

    private static void rebuildFrom(AnniSnapshot snapshot) {
        Map<String, Entry> next = new ConcurrentHashMap<>();
        if (snapshot != null) {
            String selfUsername = snapshot.mcUsername();
            String selfLower = selfUsername != null ? selfUsername.toLowerCase(Locale.ROOT) : null;

            // Own-party members first: the party is also one of the all_parties entries, and the
            // putIfAbsent below must not downgrade them.
            AnniSnapshot.Board board = snapshot.board();
            if (board != null && board.party() != null) {
                for (AnniSnapshot.MemberRef m : board.party().members()) {
                    String name = m.username();
                    if (name == null || name.isEmpty()) continue;
                    String key = name.toLowerCase(Locale.ROOT);
                    // Skip the local player — we don't outline ourselves.
                    if (selfLower != null && selfLower.equals(key)) continue;
                    next.put(key, ownPartyEntry(m.role()));
                }
            }

            // Then every other vets-anni party.
            AnniSnapshot.Event event = snapshot.event();
            if (event != null) {
                for (AnniSnapshot.PartySummary p : event.allParties()) {
                    for (AnniSnapshot.MemberRef m : p.members()) {
                        String name = m.username();
                        if (name == null || name.isEmpty()) continue;
                        String key = name.toLowerCase(Locale.ROOT);
                        if (selfLower != null && selfLower.equals(key)) continue;
                        // putIfAbsent — already-mapped OWN_PARTY entries win.
                        next.putIfAbsent(key, OTHER_PARTY_ENTRY);
                    }
                }
            }
        }
        entries.clear();
        entries.putAll(next);
        VetsLogger.debug("AnniOutlineRegistry rebuilt: {} entries", entries.size());
    }

    private static Entry ownPartyEntry(String role) {
        ChatFormatting fmt = AnniOutlinePalette.chatFormattingForRole(role);
        CustomColor outline = CustomColor.fromChatFormatting(fmt);
        return new Entry(Tier.OWN_PARTY, role, outline, fmt);
    }

    /** Outline colour of the other-vets-party tier, {@code §7}. Unlike {@link #ownPartyEntry},
     *  which derives both colours from one palette call, {@link #OTHER_PARTY_ENTRY} pairs this
     *  with a separate nametag {@link ChatFormatting#GRAY}: change both together. */
    private static final CustomColor OTHER_VETS_PARTY =
            CustomColor.fromChatFormatting(ChatFormatting.GRAY);

    private static final Entry OTHER_PARTY_ENTRY =
            new Entry(Tier.OTHER_VETS_PARTY, null, OTHER_VETS_PARTY, ChatFormatting.GRAY);

    // ── Debug API ───────────────────────────────────────────────────────
    //
    // Drives /wv debug tree anni registry …, which puts a nearby player into a chosen tier and
    // role to check the highlights without a real anni party. The next snapshot rebuild wipes
    // debug entries.

    /** Test-only: insert an arbitrary registry entry. */
    public static void debugSet(String username, Entry entry) {
        if (username == null || username.isEmpty() || entry == null) return;
        entries.put(username.toLowerCase(Locale.ROOT), entry);
        VetsLogger.debug(
                "AnniOutlineRegistry debug set: {} -> tier={} role={}",
                username,
                entry.tier(),
                entry.role());
    }

    /** Test-only: remove a username's entry (no-op if none). */
    public static void debugRemove(String username) {
        if (username == null) return;
        if (entries.remove(username.toLowerCase(Locale.ROOT)) != null) {
            VetsLogger.debug("AnniOutlineRegistry debug remove: {}", username);
        }
    }

    /** Test-only: build an OWN_PARTY entry for the given role, coloured as a
     *  snapshot rebuild would colour it. */
    public static Entry debugOwnPartyEntry(String role) {
        return ownPartyEntry(role);
    }

    /** Test-only: the canonical OTHER_VETS_PARTY entry (light grey). */
    public static Entry debugOtherPartyEntry() {
        return OTHER_PARTY_ENTRY;
    }
}
