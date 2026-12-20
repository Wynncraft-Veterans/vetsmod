package org.wynnvets.datamodels;

/**
 * GSON-deserialisable model for the {@code check_membership} ack frame:
 * temporary-server's re-serialisation of dazebot's
 * {@code GET /api/internal/check-snapshot/{name_or_uuid}} response.
 *
 * <p>Carries the membership snapshot that, among other readers, the
 * {@code /wv check} renderer and the {@code /gu invite} gate use. The
 * fields are modelled on dazebot's JSON shape; temporary-server forwards
 * an explicit subset of it, so a field added at dazebot reaches this class
 * only once temporary-server forwards it too. A field an older temporary-server
 * does not forward, {@code last_seen_observed} among them, reads as
 * {@code null}.</p>
 */
public class MembershipSnapshot {
    private String target_uuid;
    private String target_username;
    private Discord discord;
    private Boolean stage_2_active;
    private Boolean blocklisted;
    private String blocklist_reason;
    private Integer waitlist_count;
    private LastSeenObserved last_seen_observed;
    private Boolean may_invite;

    public String getTargetUuid() {
        return target_uuid;
    }

    public String getTargetUsername() {
        return target_username;
    }

    public Discord getDiscord() {
        return discord;
    }

    public boolean isStage2Active() {
        return Boolean.TRUE.equals(stage_2_active);
    }

    public boolean isBlocklisted() {
        return Boolean.TRUE.equals(blocklisted);
    }

    public String getBlocklistReason() {
        return blocklist_reason;
    }

    /**
     * Whether this snapshot bars an invite, which it does exactly when the target is blocklisted.
     * A staff snapshot says so in {@link #isBlocklisted()}. A Returners member who is not
     * confirmed staff gets only the verdict, {@code may_invite}, which a staff snapshot lacks.
     */
    public boolean blocksInvite() {
        return isBlocklisted() || Boolean.FALSE.equals(may_invite);
    }

    /**
     * Total rows in dazebot's {@code Waitlist} table. Guild-wide stat
     * (does not depend on the snapshot's target). Used by the
     * {@code /gu invite} gate to predict whether the target should be
     * routed through the waitlist instead.
     */
    public int getWaitlistCount() {
        return waitlist_count == null ? 0 : waitlist_count;
    }

    /**
     * dazebot's best-guess last-seen time ({@code MinecraftAccount.last_online}),
     * which several dazebot paths keep current, its {@code server_watcher}
     * among them. Used as a fallback when the Wynncraft API hides
     * {@code lastJoin} / {@code online} due to player privacy settings.
     * {@code null} or {@code ts == 0} means "no observation on record"; it is
     * also {@code null} when an older temporary-server's ack does not carry the
     * field.
     */
    public LastSeenObserved getLastSeenObserved() {
        return last_seen_observed;
    }

    /** dazebot's {@code last_seen_observed} object; see {@link #getLastSeenObserved()}. */
    public static class LastSeenObserved {
        private Long ts;

        /**
         * Unix seconds of the most recent recorded activity. {@code 0} (the
         * dazebot epoch sentinel) means "never observed" — treat as absent.
         */
        public long getTs() {
            return ts == null ? 0L : ts;
        }
    }

    /**
     * Discord-link sub-object. {@code linked == false} means dazebot has no
     * {@code DiscordAccount} row pointing at this MC account; all other
     * fields are {@code null}/{@code false} in that case.
     */
    public static class Discord {
        private Boolean linked;
        private String disc_uuid;
        private String disc_display;
        private String tier;
        private Boolean waitlisted_modifier;
        private Boolean hiatus;
        private Boolean in_guild;

        public boolean isLinked() {
            return Boolean.TRUE.equals(linked);
        }

        public String getDiscUuid() {
            return disc_uuid;
        }

        public String getDiscDisplay() {
            return disc_display;
        }

        public String getTier() {
            return tier;
        }

        public boolean isWaitlistedModifier() {
            return Boolean.TRUE.equals(waitlisted_modifier);
        }

        public boolean isHiatus() {
            return Boolean.TRUE.equals(hiatus);
        }

        public boolean isInGuild() {
            return Boolean.TRUE.equals(in_guild);
        }
    }
}
