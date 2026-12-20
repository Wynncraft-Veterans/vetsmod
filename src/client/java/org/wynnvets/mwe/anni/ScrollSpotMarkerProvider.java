package org.wynnvets.mwe.anni;

import com.wynntils.core.components.Models;
import com.wynntils.models.marker.type.MarkerInfo;
import com.wynntils.models.marker.type.MarkerProvider;
import com.wynntils.models.marker.type.StaticLocationSupplier;
import com.wynntils.services.map.pois.MarkerPoi;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.Location;
import com.wynntils.utils.mc.type.PoiLocation;
import com.wynntils.utils.render.Texture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.config.VetsConfigKeys;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.mwe.anni.aggressive.AnniAggressiveTicker;
import org.wynnvets.mwe.anni.state.AnniSnapshot;
import org.wynnvets.mwe.anni.state.AnniSnapshotCache;

/**
 * Wynntils {@link MarkerProvider} for the party's scroll spot: a world marker and a map icon.
 *
 * <p>A provider of our own rather than Wynntils' user-waypoint one, so the player's
 * {@code /compass} waypoint stays theirs and both show at once.</p>
 *
 * <p>The spot is the snapshot's {@code board.party.scroll_spot}, or {@code 345 45 -1315} while the
 * party's host hasn't pinned one. Outside a party there is no marker.</p>
 *
 * <p>Shown while {@link AnniAggressiveTicker#isAggressiveActive()} holds and
 * {@link VetsConfigKeys#VETS_ANNI_SCROLL_WAYPOINT} is on ({@link #isEnabled()}).
 * {@link #register()} touches {@link Models}, so it must wait for {@code CLIENT_STARTED}; see
 * {@code .claude/project_wynntils.md}, "Init order between vetsmod and Wynntils".</p>
 */
public final class ScrollSpotMarkerProvider implements MarkerProvider<MarkerPoi> {

    private static final String MARKER_NAME = "Scroll Spot";

    /** The default spot, for a party whose host hasn't pinned one.
     *  {@link org.wynnvets.mwe.anni.aggressive.AggressiveAlertDispatcher
     *  AggressiveAlertDispatcher}'s T-5m alert prints the same coordinates. */
    private static final int DEFAULT_X = 345;

    private static final int DEFAULT_Y = 45;
    private static final int DEFAULT_Z = -1315;

    private static final ScrollSpotMarkerProvider INSTANCE = new ScrollSpotMarkerProvider();
    private static volatile boolean wynntilsRegistered = false;

    /** The current marker, or {@code null} for none. Set on the thread that delivers a snapshot
     *  and read while rendering. */
    private final AtomicReference<Entry> current = new AtomicReference<>(null);

    private ScrollSpotMarkerProvider() {}

    public static ScrollSpotMarkerProvider get() {
        return INSTANCE;
    }

    /** Registers with {@link Models#Marker} and the snapshot cache. Idempotent. */
    public static void register() {
        if (wynntilsRegistered) return;
        wynntilsRegistered = true;
        Models.Marker.registerMarkerProvider(INSTANCE);
        AnniSnapshotCache.addListener(INSTANCE::onSnapshot);
        // Show a marker now if a snapshot is already cached.
        INSTANCE.onSnapshot(AnniSnapshotCache.latest());
        VetsLogger.debug("ScrollSpotMarkerProvider registered with Wynntils");
    }

    /** Debug: shows a local-only marker until the next snapshot, for
     *  {@code /wv debug tree anni scrollspot localinject <x> <y> <z>}. */
    public void debugSet(int x, int y, int z) {
        current.set(Entry.at(x, y, z));
        VetsLogger.debug("ScrollSpotMarkerProvider.debugSet {} {} {}", x, y, z);
    }

    /** Debug: removes the marker until the next snapshot. */
    public void debugClear() {
        current.set(null);
        VetsLogger.debug("ScrollSpotMarkerProvider.debugClear");
    }

    private void onSnapshot(AnniSnapshot snapshot) {
        Entry next = computeEntry(snapshot);
        current.set(next);
    }

    private static Entry computeEntry(AnniSnapshot snapshot) {
        if (snapshot == null) return null;
        AnniSnapshot.Board board = snapshot.board();
        if (board == null || board.party() == null) return null;
        AnniSnapshot.ScrollSpot spot = board.party().scrollSpot();
        if (spot != null) {
            return Entry.at(spot.x(), spot.y(), spot.z());
        }
        // In a party, but the host hasn't pinned a spot.
        return Entry.at(DEFAULT_X, DEFAULT_Y, DEFAULT_Z);
    }

    @Override
    public Stream<MarkerInfo> getMarkerInfos() {
        Entry entry = current.get();
        return entry == null ? Stream.empty() : Stream.of(entry.markerInfo);
    }

    @Override
    public Stream<MarkerPoi> getPois() {
        Entry entry = current.get();
        return entry == null ? Stream.empty() : Stream.of(entry.poi);
    }

    @Override
    public boolean isEnabled() {
        return current.get() != null
                && AnniAggressiveTicker.isAggressiveActive()
                && VetsConfig.get(VetsConfigKeys.VETS_ANNI_SCROLL_WAYPOINT);
    }

    /** The {@link MarkerInfo} and {@link MarkerPoi} pair, built once per spot change rather than
     *  once per frame. */
    private record Entry(MarkerInfo markerInfo, MarkerPoi poi) {
        static Entry at(int x, int y, int z) {
            Location loc = new Location(x, y, z);
            // Wynntils draws a beam for every marker, and a null beam colour crashes the render
            // thread (.claude/vetsmod_rendering.md, "Render-pipeline lessons"). Dark red clashes
            // with none of the other anni colours. White leaves the icon untinted.
            //
            // Texture.MAP is the 14x14 map icon. MAP_ICON is the 21x38 content-book tab.
            CustomColor beacon = CustomColor.fromChatFormatting(ChatFormatting.DARK_RED);
            MarkerInfo info =
                    new MarkerInfo(
                            MARKER_NAME,
                            new StaticLocationSupplier(loc),
                            Texture.MAP,
                            beacon,
                            CommonColors.WHITE,
                            CommonColors.WHITE,
                            null);
            MarkerPoi poi = new MarkerPoi(PoiLocation.fromLocation(loc), MARKER_NAME, Texture.MAP);
            return new Entry(info, poi);
        }
    }
}
