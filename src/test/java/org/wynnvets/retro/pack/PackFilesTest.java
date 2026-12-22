package org.wynnvets.retro.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** Tests for {@link PackFiles}: a text that is no id, and a folder's listing. */
class PackFilesTest {

    @Test
    void aTextNotAnIdHasNoFile() {
        String notAnId = "Not An Id";

        assertNull(PackFiles.textureFile(notAnId));
        assertNull(PackFiles.modelFile(notAnId));
        assertNull(PackFiles.equipmentFile(notAnId));
    }

    @Test
    void aFoldersJsonFilesAreThoseOfThatNamespaceAndFolderAlone() {
        // JDT can't see that file() returns this same pack.
        @SuppressWarnings("resource")
        MemoryPack pack =
                new MemoryPack("pack")
                        .file("minecraft:models/item/a.json", "{}")
                        .file("minecraft:models/item/a.png", "{}")
                        .file("minecraft:models/block/b.json", "{}")
                        .file("other:models/item/c.json", "{}");

        assertEquals(
                List.of(Identifier.parse("minecraft:models/item/a.json")),
                PackFiles.jsonFiles(pack, "minecraft", "models/item"));
    }
}
