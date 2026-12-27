package org.wynnvets.mwe.anni;

import com.wynntils.core.components.Services;
import com.wynntils.services.mapdata.attributes.DefaultMapAttributes;
import com.wynntils.services.mapdata.attributes.MapAttributesBuilder;
import com.wynntils.services.mapdata.attributes.MapMarkerOptionsBuilder;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.features.type.MapLocation;
import com.wynntils.services.mapdata.impl.MapCategoryImpl;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.services.mapdata.type.MapCategory;
import com.wynntils.services.mapdata.type.MapIcon;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.Location;
import com.wynntils.utils.render.Texture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.aggressive.AnniAggressiveTicker;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Wynntils map data provider for the party's scroll spot: a world marker and a map icon.
 *
 * <p>A provider of our own rather than Wynntils' user markers, so the player's {@code /compass}
 * waypoint stays theirs and both show at once.</p>
 *
 * <p>The spot is the snapshot's {@code board.party.scroll_spot}, or {@code 345 45 -1315} while the
 * party's host hasn't pinned one. Outside a party there is no marker.</p>
 *
 * <p>Shown while {@link AnniAggressiveTicker#isAggressiveActive()} holds and
 * {@link VetsConfigKeys#VETS_ANNI_SCROLL_WAYPOINT} is on ({@link #isShown()}).
 * {@link #register()} touches {@link Services}, so it must wait for {@code CLIENT_STARTED}; see
 * {@code .claude/project_wynntils.md}, "Init order between vetsmod and Wynntils".</p>
 */
public final class ScrollSpotMarkerProvider extends BuiltInProvider {

    private static final String MARKER_NAME = "Scroll Spot";

    /** Names the provider, the category, the marker and its icon, each in a list of its own. */
    private static final String ID = "vetsmod-scroll-spot";

    /** The default spot, for a party whose host hasn't pinned one. */
    public static final Location DEFAULT_SPOT = new Location(345, 45, -1315);

    private static final ScrollSpotMarkerProvider INSTANCE = new ScrollSpotMarkerProvider();
    private static volatile boolean wynntilsRegistered = false;

    /** The current spot, or {@code null} for none. Set on the thread that delivers a snapshot and
     *  read while rendering. */
    private final AtomicReference<Location> current = new AtomicReference<>(null);

    private ScrollSpotMarkerProvider() {}

    public static ScrollSpotMarkerProvider get() {
        return INSTANCE;
    }

    /** Registers with {@link Services#MapData} and the snapshot cache. Idempotent. */
    public static void register() {
        if (wynntilsRegistered) return;
        wynntilsRegistered = true;
        // Toggleable: no other provider depends on it.
        Services.MapData.registerBuiltInProvider(INSTANCE, "vetsmod", true);
        AnniSnapshotCache.addListener(INSTANCE::onSnapshot);
        // Show a marker now if a snapshot is already cached.
        INSTANCE.onSnapshot(AnniSnapshotCache.latest());
        VetsLogger.debug("ScrollSpotMarkerProvider registered with Wynntils");
    }

    /** Debug: shows a local-only marker until the next snapshot, for
     *  {@code /wv debug tree anni scrollspot localinject <x> <y> <z>}. */
    public void debugSet(int x, int y, int z) {
        current.set(new Location(x, y, z));
        VetsLogger.debug("ScrollSpotMarkerProvider.debugSet {} {} {}", x, y, z);
    }

    /** Debug: removes the marker until the next snapshot. */
    public void debugClear() {
        current.set(null);
        VetsLogger.debug("ScrollSpotMarkerProvider.debugClear");
    }

    private void onSnapshot(AnniSnapshot snapshot) {
        current.set(computeSpot(snapshot));
    }

    private static Location computeSpot(AnniSnapshot snapshot) {
        if (snapshot == null) return null;
        AnniSnapshot.Board board = snapshot.board();
        if (board == null || board.party() == null) return null;
        AnniSnapshot.ScrollSpot spot = board.party().scrollSpot();
        // In a party, but the host may not have pinned a spot.
        return spot == null ? DEFAULT_SPOT : new Location(spot.x(), spot.y(), spot.z());
    }

    private static boolean isShown() {
        return AnniAggressiveTicker.isAggressiveActive()
                && VetsConfig.get(VetsConfigKeys.VETS_ANNI_SCROLL_WAYPOINT);
    }

    @Override
    public String getProviderId() {
        return ID;
    }

    // Wynntils looks the name and description up in its own translations unless they are
    // overridden.
    @Override
    public Component getName() {
        return Component.literal("Vetsmod " + MARKER_NAME);
    }

    @Override
    public Component getDescription() {
        return Component.literal("Your annihilation party's scroll spot");
    }

    /** The marker, while there is a spot and it is shown. Wynntils asks every frame. */
    @Override
    public Stream<MapFeature> getFeatures() {
        Location spot = current.get();
        return reuseFeatures(
                spot != null && isShown() ? Stream.of(spot) : Stream.empty(),
                ScrollSpotMarkerProvider::markerAt);
    }

    @Override
    public Stream<MapCategory> getCategories() {
        return Stream.of(new MapCategoryImpl(ID, MARKER_NAME, null));
    }

    @Override
    public Stream<MapIcon> getIcons() {
        return Stream.of(ScrollSpotIcon.INSTANCE);
    }

    /** Nothing to reload: the spot comes from the snapshots. */
    @Override
    public void reloadData() {}

    private static MapLocation markerAt(Location spot) {
        // The icon and the distance in the world, with the name only on the map, under the pointer.
        // Dark red clashes with none of the other anni colours. The priority is that of Wynntils'
        // own user markers, which draws it above the map's other icons.
        return new MapLocationImpl(
                ID,
                ID,
                new MapAttributesBuilder()
                        .setPriority(1000)
                        .setLabel(MARKER_NAME)
                        .setLabelVisibility(DefaultMapAttributes.LABEL_NEVER)
                        .setIcon(ScrollSpotIcon.INSTANCE.getIconId())
                        .setHasMarker(true)
                        .setMarkerOptions(
                                new MapMarkerOptionsBuilder()
                                        .withHasLabel(false)
                                        .withBeaconColor(
                                                CustomColor.fromChatFormatting(
                                                        ChatFormatting.DARK_RED))
                                        .build())
                        .asLocationAttributes()
                        .build(),
                spot);
    }

    /** {@link Texture#MAP}, the 14x14 map icon, which Wynntils' own map icons don't include.
     *  ({@code MAP_ICON} is the 21x38 content-book tab.) */
    private enum ScrollSpotIcon implements MapIcon {
        INSTANCE;

        @Override
        public String getIconId() {
            return ID;
        }

        @Override
        public Identifier getIdentifier() {
            return Texture.MAP.identifier();
        }

        @Override
        public int getWidth() {
            return Texture.MAP.width();
        }

        @Override
        public int getHeight() {
            return Texture.MAP.height();
        }
    }
}
