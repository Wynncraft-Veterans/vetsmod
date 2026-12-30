package org.wynnvets.guild;

import org.apache.commons.lang3.StringUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;

/**
 * The player's rank in Returners when Wynntils last knew it, for the sessions in which it does not.
 *
 * <p>Wynntils reads the rank from the character menu on a world join, so it has none for a player
 * who queues straight from the hub. {@code vetsmod_guild_system.md} §1 has the other cases.</p>
 *
 * <p>Stored per install, with the account it belongs to. It can be out of date: use it for a label,
 * never to allow something.</p>
 */
final class LastKnownRank {

    private LastKnownRank() {}

    /** Stores the rank Wynntils has now, if any. Only for a player in Returners. */
    static void update() {
        String rank = GuildStateManager.liveRank();
        if (rank.isEmpty() || rank.equals(get())) return;
        VetsConfig.setString(VetsConfigKeys.VETS_LAST_KNOWN_RANK, rank);
        VetsConfig.setString(VetsConfigKeys.VETS_LAST_KNOWN_RANK_OWNER, GuildChecker.accountName());
        VetsLogger.debug("Last known guild rank is now {}", rank);
    }

    /** The stored rank, such as {@code Captain}, or an empty string if this account has none. */
    static String get() {
        String owner = VetsConfig.getString(VetsConfigKeys.VETS_LAST_KNOWN_RANK_OWNER);
        return GuildChecker.ownedByOtherAccount(owner, GuildChecker.accountName())
                ? StringUtils.EMPTY
                : VetsConfig.getString(VetsConfigKeys.VETS_LAST_KNOWN_RANK);
    }
}
