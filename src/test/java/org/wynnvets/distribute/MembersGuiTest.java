package org.wynnvets.distribute;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wynntils.models.containers.containers.GuildMemberListContainer;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link MembersGui} — its page buttons and tile area against Wynntils' own description
 * of the same menu, and the page-turn check the walker waits on.
 *
 * <p>{@link GuildMemberListContainer} is what {@link MembersGui} mirrors, so a Wynntils update
 * that follows a change to the menu fails here. Its title pattern has no getter and is not
 * compared.</p>
 */
class MembersGuiTest {

    @Test
    void thePageButtonsAreWhereWynntilsHasThem() {
        GuildMemberListContainer wynntils = new GuildMemberListContainer();

        assertEquals(wynntils.getNextItemSlot(), MembersGui.NEXT_PAGE_SLOT);
        assertEquals(
                wynntils.getNextItemPattern().pattern(), MembersGui.NEXT_PAGE_PATTERN.pattern());
        assertEquals(wynntils.getPreviousItemSlot(), MembersGui.PREVIOUS_PAGE_SLOT);
        assertEquals(
                wynntils.getPreviousItemPattern().pattern(),
                MembersGui.PREVIOUS_PAGE_PATTERN.pattern());
    }

    @Test
    void theTilesAreWynntilsItemSlotsAndNoOthers() {
        // Every slot of the six-row menu and the player's inventory under it, and -1, which
        // MembersListSearcher.onSetSlot could hand on from an event.
        List<Integer> tiles =
                IntStream.range(-1, 90).filter(MembersGui::isTileSlot).boxed().toList();

        assertEquals(new GuildMemberListContainer().getBounds().getSlots(), tiles);
    }

    // ----- pageTurned -----

    /** The page a click was made from: slots 2 and 3, the first two tiles of row 0. */
    private static final Map<Integer, String> OLD_PAGE = Map.of(2, "Metrafish", 3, "Holidaze");

    @Test
    void pageTurned_falseOnAPartlyUpdatedPage() {
        assertFalse(
                MembersGui.pageTurned(OLD_PAGE, Map.of(2, "Wenweia", 3, "Holidaze")),
                "a slot still holding its old name means the page has not finished turning");
    }

    @Test
    void pageTurned_trueWhenATileNameRecursInAnotherSlot() {
        // Tile names are not unique: one member's legacy name can be another's current
        // name. On the turned page the shared name sits in a different slot.
        assertTrue(MembersGui.pageTurned(OLD_PAGE, Map.of(2, "Wenweia", 3, "Metrafish")));
    }

    @Test
    void pageTurned_falseOnAnEmptyPage() {
        assertFalse(
                MembersGui.pageTurned(OLD_PAGE, Map.of()),
                "an empty scan proves nothing: the tiles may be mid-update");
    }
}
