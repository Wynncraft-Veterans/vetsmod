package org.wynnvets.retro.manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.wynnvets.retro.manifest.ScreenSections.SlotFill;

/**
 * Tests for the shipped screen rows ({@link ScreenSections}): the slot fills, that none
 * is on a screen that keeps Wynncraft's label, and that Wynntils still has each setting. See
 * {@link ShippedFiles ShippedFiles}.
 */
class ShippedScreensTest {

    /** Wynntils' class of each feature or overlay the {@code wynntils_config} rows name. */
    private static final Map<String, String> WYNNTILS_CLASSES =
            Map.of(
                    "ItemHighlight",
                    "com.wynntils.features.inventory.ItemHighlightFeature",
                    "CustomPlayerListOverlay",
                    "com.wynntils.overlays.CustomPlayerListOverlay",
                    "UnidentifiedItemIcon",
                    "com.wynntils.features.inventory.UnidentifiedItemIconFeature",
                    "MountJumpBar",
                    "com.wynntils.features.ui.MountJumpBarFeature",
                    "WynntilsContentBook",
                    "com.wynntils.features.ui.WynntilsContentBookFeature");

    /** The title the real {@code container_titles} rows give a Wynntils container class. */
    private static Optional<String> realTitle(String containerClass) throws IOException {
        return RetroManifest.load().screens().containerTitles().stream()
                .filter(row -> row.containers().matcher(containerClass).matches())
                .map(ScreenSections.ContainerTitle::title)
                .findFirst();
    }

    @Test
    void theSlotFillsStartWithThePlayersSlotsAndEndWithEveryOtherScreensSlots() throws IOException {
        // What the rows between pick on each screen, and in which glass, RetroSlotsTest pins.
        List<SlotFill> fills = RetroManifest.load().screens().slotFills();
        SlotFill.ContainerSlots last = (SlotFill.ContainerSlots) fills.get(fills.size() - 1);

        assertEquals(new SlotFill.PlayerSlots(), fills.get(0));
        assertEquals(".*", last.titles().pattern());
        assertTrue(last.all());
        assertTrue(last.fallback());
    }

    @Test
    void noSlotFillsRowNamesAContainerThatKeepsWynncraftsLabel() throws IOException {
        // Slot fills apply only on a screen whose label retro draws, so a container row on a
        // class whose title row is keep would never paint.
        ScreenSections screens = RetroManifest.load().screens();
        List<String> kept =
                List.of(
                        "AbilityTreeContainer",
                        "AbilityTreeResetContainer",
                        "AspectsContainer",
                        "StoreContainer",
                        "StorePageContainer");
        for (String name : kept) {
            assertEquals(Optional.of(RetroManifest.KEEP), realTitle(name), name);
        }
        for (ScreenSections.ContainerTitle row : screens.containerTitles()) {
            if (!row.title().equals(RetroManifest.KEEP)) continue;
            assertTrue(
                    kept.stream().anyMatch(name -> row.containers().matcher(name).matches()),
                    row.containers().pattern() + " needs a class in this list");
        }
        for (SlotFill fill : screens.slotFills()) {
            if (!(fill instanceof SlotFill.ContainerSlots row) || row.containers() == null)
                continue;
            for (String name : kept) {
                assertFalse(
                        row.containers().matcher(name).matches(),
                        row.containers().pattern() + " never paints on " + name);
            }
        }
    }

    @Test
    void everyWynntilsSettingIsAFieldOfItsFeatureOrOverlay()
            throws ReflectiveOperationException, IOException {
        // A setting Wynntils has renamed is never found in game, and retro goes without it.
        for (WynntilsSetting setting : RetroManifest.load().wynntilsConfig()) {
            Set<String> fields = new HashSet<>();
            Class<?> type =
                    Class.forName(
                            WYNNTILS_CLASSES.get(setting.feature()),
                            false,
                            ShippedScreensTest.class.getClassLoader());
            for (; type != null; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    fields.add(field.getName());
                }
            }
            assertTrue(fields.contains(setting.config()), setting.toString());
        }
    }
}
