package org.wynnvets.debug.dump;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.wynnvets.chat.ChatUtils;
import org.wynnvets.logging.VetsLogger;
import org.wynnvets.util.ContainerScreens;

/**
 * Dumps every item in the open container screen to one JSON file under {@code
 * vetsmod/dumps/containers/} ({@link DumpFiles}): the screen's title and menu, then one entry per
 * non-empty slot holding what {@link ItemDumpHandler#describe} says of a single item.
 *
 * <p>This is a <b>debug-only</b> utility, activated like the item dump ({@code /wv debug set
 * itemDump true}), with shift held while pressing numpad {@code +}.</p>
 */
public final class ContainerDumpHandler {

    /**
     * Dump format version. Bump whenever the JSON schema changes in a way that would break diff
     * tooling or analysis scripts.
     *
     * <ul>
     *   <li><b>1</b> — initial version; each {@code slots[].item} is an item dump of {@link
     *       ItemDumpHandler#DUMP_FORMAT_VERSION} 4 without its header, {@code hoveredSlot} or
     *       {@code capturedTooltip}</li>
     * </ul>
     */
    public static final int DUMP_FORMAT_VERSION = 1;

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ContainerDumpHandler() {}

    /**
     * Dumps the open container's items to a new file and says in chat where it went, or says
     * that no container is open. The file is written on the render thread once every item's
     * retro block is in.
     */
    public static void dump() {
        var screen = ContainerScreens.current();
        if (screen == null) {
            ChatUtils.sendLocalMessage(
                    Component.literal("No container open. Open one to dump its items.")
                            .withStyle(ChatFormatting.YELLOW));
            return;
        }
        AbstractContainerMenu menu = screen.getMenu();

        LocalDateTime now = LocalDateTime.now();
        JsonObject root = ItemDumpHandler.header(now, DUMP_FORMAT_VERSION);
        Component title = screen.getTitle();
        root.addProperty("screenTitle_raw", title.getString());
        root.addProperty("screenTitle_formatted", ComponentDumps.formatComponentWithCodes(title));
        root.add("screenTitle_tree", ComponentDumps.componentToJson(title));
        root.addProperty(
                "screenTitle_codepoints", ComponentDumps.toCodepointString(title.getString()));
        root.addProperty("screenClass", screen.getClass().getName());
        root.addProperty("containerId", menu.containerId);
        root.addProperty("menuType", menuType(menu));
        root.addProperty("slotCount", menu.slots.size());

        JsonArray slots = new JsonArray();
        List<CompletableFuture<?>> pending = new ArrayList<>();
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            JsonObject entry = new JsonObject();
            // The number macros / ServerboundContainerClickPacket want.
            entry.addProperty("menuSlotIndex", slot.index);
            entry.addProperty("containerSlotIndex", slot.getContainerSlot());
            entry.addProperty("playerInventory", slot.container instanceof Inventory);
            // Wynncraft chest GUIs are 9 columns wide.
            entry.addProperty("row", slot.getContainerSlot() / 9);
            entry.addProperty("column", slot.getContainerSlot() % 9);
            slots.add(entry);
            pending.add(
                    ItemDumpHandler.describe(stack, false)
                            .thenAccept(item -> entry.add("item", item)));
        }
        root.addProperty("itemCount", slots.size());
        root.add("slots", slots);

        String fileName =
                ItemDumpHandler.fileName(
                        ChatFormatting.stripFormatting(title.getString()).strip(), now);
        // Every retro block completes on the render thread, never exceptionally.
        CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new))
                .thenRun(() -> write(root, fileName, slots.size()));
    }

    /** The menu's registered type, or why there is none (the player's own inventory has none). */
    private static String menuType(AbstractContainerMenu menu) {
        try {
            return String.valueOf(BuiltInRegistries.MENU.getKey(menu.getType()));
        } catch (UnsupportedOperationException e) {
            return "none (" + menu.getClass().getSimpleName() + ")";
        }
    }

    /** Writes the dump and says in chat where it went. Render thread. */
    private static void write(JsonObject root, String fileName, int itemCount) {
        try {
            Path outFile = DumpFiles.write("containers", fileName, GSON.toJson(root));
            ChatUtils.sendLocalMessage(
                    Component.literal(itemCount + " items dumped to ")
                            .withStyle(ChatFormatting.GREEN)
                            .append(Component.literal(fileName).withStyle(ChatFormatting.YELLOW)));
            VetsLogger.info("Container dumped to {}", outFile);
        } catch (IOException | RuntimeException e) {
            VetsLogger.error("Failed to write container dump: {}", e.getMessage());
            ChatUtils.sendLocalMessage(
                    Component.literal("Failed to dump container: " + e.getMessage())
                            .withStyle(ChatFormatting.RED));
        }
    }
}
