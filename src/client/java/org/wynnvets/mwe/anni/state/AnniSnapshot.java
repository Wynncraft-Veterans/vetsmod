package org.wynnvets.mwe.anni.state;

import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.List;
import org.wynnvets.util.Json;

/**
 * Immutable Gson-deserialised mirror of the anni snapshot dict.
 *
 * <p>The wire shape is owned by vets-anni's {@code app/domain/snapshot.py::assemble_snapshot} and
 * documented in {@code vets-anni/.claude/snapshot_integration.md}.</p>
 *
 * <p>A sub-object is absent when its state doesn't apply ({@link #event} is null until vets-anni
 * has an {@code AnniEvent} row, for instance), so callers must null-check every nested access.
 * Accessors returning a {@code boolean}, a list or an {@code int} map a missing field to
 * {@code false}, an empty list or {@code 0}.</p>
 *
 * <p>The snake_case fields are the JSON keys, in both directions: {@code /wv debug tree anni time}
 * serialises the live snapshot, edits the tree and reads it back through {@link #fromJson}. A
 * record, or renamed fields, would need a {@code TypeAdapter}.</p>
 */
public final class AnniSnapshot {

    private Integer schema_version;
    private String mc_uuid;
    private String mc_username;
    private Event event;
    private Registration registration;
    private Rsvp rsvp;
    private Board board;
    private Attendance attendance;
    private List<String> organisers;
    private List<String> organiser_usernames;

    public int schemaVersion() {
        return schema_version != null ? schema_version : 0;
    }

    public String mcUuid() {
        return mc_uuid;
    }

    public String mcUsername() {
        return mc_username;
    }

    public Event event() {
        return event;
    }

    public Registration registration() {
        return registration;
    }

    public Rsvp rsvp() {
        return rsvp;
    }

    public Board board() {
        return board;
    }

    public Attendance attendance() {
        return attendance;
    }

    public List<String> organisers() {
        return organisers != null ? organisers : Collections.emptyList();
    }

    /** Usernames of every organiser (lead and party hosts), in the same order as
     *  {@link #organisers()}. Names rather than UUIDs, because Wynncraft exposes party members by
     *  username only and the party report
     *  ({@link org.wynnvets.listeners.PartyRosterListener PartyRosterListener}) matches against
     *  them. */
    public List<String> organiserUsernames() {
        return organiser_usernames != null ? organiser_usernames : Collections.emptyList();
    }

    /** Hydrate from the JSON shape produced by vets-anni. */
    public static AnniSnapshot fromJson(JsonObject json) {
        return Json.GSON.fromJson(json, AnniSnapshot.class);
    }

    public static final class Event {
        private Long stamp_epoch;
        private Boolean announced;
        private Prediction prediction;
        private List<PartySummary> all_parties;

        public Long stampEpoch() {
            return stamp_epoch;
        }

        public boolean announced() {
            return Boolean.TRUE.equals(announced);
        }

        public Prediction prediction() {
            return prediction;
        }

        /** Schema v2: every party of the active event with its members. Empty when there are none,
         *  and on a v1 payload, which lacks the field. */
        public List<PartySummary> allParties() {
            return all_parties != null ? all_parties : Collections.emptyList();
        }
    }

    /** Schema v2 {@code event.all_parties[]} entry: one anni party and its members. */
    public static final class PartySummary {
        // Read only by Gson: the anni debug commands write the snapshot back out.
        @SuppressWarnings("unused")
        private Integer ordinal;

        private List<MemberRef> members;

        public List<MemberRef> members() {
            return members != null ? members : Collections.emptyList();
        }
    }

    public static final class Prediction {
        private Long earliest_epoch;
        private Long median_epoch;
        private Long latest_epoch;
        private Double window_hours;

        public Long earliestEpoch() {
            return earliest_epoch;
        }

        public Long medianEpoch() {
            return median_epoch;
        }

        public Long latestEpoch() {
            return latest_epoch;
        }

        public double windowHours() {
            return window_hours != null ? window_hours : 0.0;
        }
    }

    public static final class Registration {
        private Boolean registered;

        // Read only by Gson: the anni debug commands write the snapshot back out.
        @SuppressWarnings("unused")
        private Boolean core;

        private List<RoleEntry> roles;

        public boolean registered() {
            return Boolean.TRUE.equals(registered);
        }

        public List<RoleEntry> roles() {
            return roles != null ? roles : Collections.emptyList();
        }
    }

    public static final class RoleEntry {
        private String role;
        private String title;
        private String url;

        public String role() {
            return role;
        }

        public String title() {
            return title;
        }

        public String url() {
            return url;
        }
    }

    public static final class Rsvp {
        private String notice;
        private Long updated_at;
        private Boolean revoked;

        public String notice() {
            return notice;
        }

        public Long updatedAt() {
            return updated_at;
        }

        public boolean revoked() {
            return Boolean.TRUE.equals(revoked);
        }
    }

    public static final class Board {
        private String state;
        private Party party;
        private String role;
        private String wont_reason;

        public String state() {
            return state;
        }

        public Party party() {
            return party;
        }

        public String role() {
            return role;
        }

        public String wontReason() {
            return wont_reason;
        }
    }

    public static final class Party {
        private Integer ordinal;
        private String world;

        // Read only by Gson: the anni debug commands write the snapshot back out.
        @SuppressWarnings("unused")
        private String result;

        private PlayerRef host;
        private List<MemberRef> members;
        private ScrollSpot scroll_spot;

        public int ordinal() {
            return ordinal != null ? ordinal : 0;
        }

        public String world() {
            return world;
        }

        public PlayerRef host() {
            return host;
        }

        public List<MemberRef> members() {
            return members != null ? members : Collections.emptyList();
        }

        /** Schema v3: the scroll spot the party host has set with
         *  {@code /wv debug tree anni scrollspot}, or null. vets-anni clears it at grace-wipe. */
        public ScrollSpot scrollSpot() {
            return scroll_spot;
        }
    }

    /** Schema v3 {@code board.party.scroll_spot}. vets-anni writes and clears the three
     *  coordinates together, so an instance always has all of them. */
    public static final class ScrollSpot {
        /** The spot of a party whose host has not set one. */
        public static final ScrollSpot DEFAULT = new ScrollSpot(345, 45, -1315);

        private Integer x;
        private Integer y;
        private Integer z;

        private ScrollSpot(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        /** For Gson. */
        private ScrollSpot() {}

        public int x() {
            return x != null ? x : 0;
        }

        public int y() {
            return y != null ? y : 0;
        }

        public int z() {
            return z != null ? z : 0;
        }
    }

    public static final class PlayerRef {
        // Read only by Gson: the anni debug commands write the snapshot back out.
        @SuppressWarnings("unused")
        private String uuid;

        private String username;

        public String username() {
            return username;
        }
    }

    public static final class MemberRef {
        private String uuid;
        private String username;
        private String role;

        public String uuid() {
            return uuid;
        }

        public String username() {
            return username;
        }

        public String role() {
            return role;
        }
    }

    public static final class Attendance {
        private Integer band;
        private String label;
        private String notice_effective;

        public int band() {
            return band != null ? band : 0;
        }

        public String label() {
            return label;
        }

        public String noticeEffective() {
            return notice_effective;
        }
    }
}
