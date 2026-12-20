package org.wynnvets.util;

import com.wynntils.core.text.StyledText;
import com.wynntils.utils.mc.McUtils;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Which container screen is open right now, asked in three ways that are not interchangeable.
 * Each answers {@code null} when no such screen is open.
 *
 * <ul>
 *   <li>{@link #currentWithId(int)}: is the menu the caller bound still the one on screen? Another
 *       id means the menu was replaced, and clicks sent with the old id would be ignored (a vanilla
 *       server drops them without replying, and Wynncraft is presumed to).</li>
 *   <li>{@link #currentWithTitle(Pattern)}: is a menu of this kind on screen? Wynncraft can give a
 *       menu a new id when it refreshes it, so a caller that must survive a refresh, or rebind
 *       after one, cannot go by the id.</li>
 *   <li>{@link #current()}: is any container screen on screen?</li>
 * </ul>
 */
public final class ContainerScreens {

    /** The open container screen, whatever its id or title. */
    public static AbstractContainerScreen<?> current() {
        if (McUtils.screen() instanceof AbstractContainerScreen<?> screen) {
            return screen;
        }
        return null;
    }

    /**
     * The open container screen if its menu's id is {@code containerId}. The {@code -1} that
     * callers hold while nothing is bound is compared like any other id.
     */
    public static AbstractContainerScreen<?> currentWithId(int containerId) {
        if (McUtils.screen() instanceof AbstractContainerScreen<?> screen
                && screen.getMenu().containerId == containerId) {
            return screen;
        }
        return null;
    }

    /**
     * The open container screen if its title matches {@code titlePattern}, whatever its id. The
     * pattern is tested against the title with its § codes ({@link StyledText#matches(Pattern)}),
     * so one that means to ignore formatting must allow for them.
     */
    public static AbstractContainerScreen<?> currentWithTitle(Pattern titlePattern) {
        if (McUtils.screen() instanceof AbstractContainerScreen<?> screen
                && StyledText.fromComponent(screen.getTitle()).matches(titlePattern)) {
            return screen;
        }
        return null;
    }

    private ContainerScreens() {}
}
