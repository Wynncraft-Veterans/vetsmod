package org.wynnvets.debug.dump;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.config.VetsConfig;
import org.wynnvets.debug.DebugConfigManager;
import org.wynnvets.items.LegacyItemHandler;
import org.wynnvets.listeners.ServerConnectionListener;

/**
 * Polls the numpad {@code +} key each client tick and, when
 * {@link DebugConfigManager#ITEM_DUMP} is enabled, dumps the hovered
 * item via {@link ItemDumpHandler}, or with shift held every item in the
 * open container via {@link ContainerDumpHandler}.
 *
 * <p>This is a <b>debug-only</b> utility.  Call {@link #register()}
 * once during client initialisation.</p>
 */
public final class DebugKeyHandler {

    /** Prevent accidental duplicate event registration. */
    private static boolean registered = false;

    /** Tracks the previous client tick's key state so we fire once per press. */
    private static boolean itemDumpKeyWasDown = false;

    /**
     * When focus is lost, ignore key presses until we observe a release after
     * focus returns. This prevents stale key state from triggering a dump.
     */
    private static boolean suppressUntilKeyRelease = false;

    private DebugKeyHandler() {}

    /**
     * Registers the tick handler.  Safe to call multiple times: the
     * {@code registered} guard makes repeat calls no-ops.  Without it each
     * call would add another listener, since Fabric's event registration
     * appends without de-duplicating.
     */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        ClientTickEvents.END_CLIENT_TICK.register(
                client -> {
                    if (!ServerConnectionListener.onWynncraft()
                            || !VetsConfig.get(DebugConfigManager.ITEM_DUMP)) {
                        itemDumpKeyWasDown = false;
                        suppressUntilKeyRelease = false;
                        return;
                    }

                    if (client == null || client.getWindow() == null) {
                        itemDumpKeyWasDown = false;
                        suppressUntilKeyRelease = true;
                        return;
                    }

                    Window window = client.getWindow();
                    if (window.handle() == 0L) {
                        itemDumpKeyWasDown = false;
                        suppressUntilKeyRelease = true;
                        return;
                    }

                    if (!window.isFocused()) {
                        itemDumpKeyWasDown = false;
                        suppressUntilKeyRelease = true;
                        return;
                    }

                    boolean isDown = InputConstants.isKeyDown(InputConstants.KEY_ADD);

                    if (suppressUntilKeyRelease) {
                        if (!isDown) {
                            suppressUntilKeyRelease = false;
                        }
                        itemDumpKeyWasDown = isDown;
                        return;
                    }

                    if (isDown && !itemDumpKeyWasDown && isShiftDown()) {
                        ContainerDumpHandler.dump();
                    } else if (isDown && !itemDumpKeyWasDown) {
                        ItemStack hovered = LegacyItemHandler.currentItemStack;
                        if (hovered != null && !hovered.isEmpty()) {
                            ItemDumpHandler.dump(hovered);
                        } else {
                            ChatUtils.sendLocalMessage(
                                    Component.literal(
                                                    "No item under cursor. Hover over an item in an inventory.")
                                            .withStyle(ChatFormatting.YELLOW));
                        }
                    }
                    itemDumpKeyWasDown = isDown;
                });
    }

    private static boolean isShiftDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }
}
