package org.wynnvets.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Pins what {@link VetsConfigDefaults} must hold for the settings to work: every stored key has a
 * default, a user key's default is of the kind {@code /wv config} types it as, and the looks a
 * player opts in to start off. The default values themselves are not repeated here.
 *
 * <p>NOTE: {@link VetsConfigDefaults} has no static state, and the one other class it loads,
 * {@code DebugConfigManager}, holds only strings and an immutable map, so nothing here needs a
 * running client. {@link VetsConfig} itself cannot load in a test: its {@code CONFIG_FILE} asks
 * {@code FabricLoader} for the game directory.</p>
 */
class VetsConfigDefaultsTest {

    /** {@link VetsConfig}'s setters and {@code load()} skip a key with no default, so without
     *  one a setting could never change. */
    @Test
    void everyKeyButTheUnsetTriStateHasADefault() {
        Set<String> missing = new TreeSet<>(VetsConfigKeysTest.EXPECTED.values());
        missing.removeAll(VetsConfigDefaults.firstRunValues().keySet());
        // save() leaves an unset tri-state out, so config.yml has no line for it.
        assertEquals(Set.of("handleSpoilers"), missing);
    }

    /** {@code /wv config <key> default} reads the default as the kind it types the key as. */
    @Test
    void everyUserKeysDefaultIsOfItsKind() {
        Map<String, Object> values = VetsConfigDefaults.firstRunValues();
        for (String key : VetsConfigSchema.USER_CONFIG_KEYS) {
            if (VetsConfigSchema.isTriStateKey(key)) continue;
            Class<?> kind =
                    VetsConfigSchema.isIntKey(key)
                            ? Long.class
                            : VetsConfigSchema.isStringKey(key) ? String.class : Boolean.class;
            assertInstanceOf(kind, values.get(key), key);
        }
    }

    /** A first run has vetsmod turned on: off, it does nothing at all. */
    @Test
    void vetsmodStartsTurnedOn() {
        assertEquals(true, VetsConfigDefaults.firstRunValues().get("enabled"));
    }

    /** Installing vetsmod must not change how Wynncraft or the main menu looks. */
    @Test
    void theOptInLooksStartOff() {
        Map<String, Object> values = VetsConfigDefaults.firstRunValues();
        for (String key : List.of("retroTextures", "extrasPanorama")) {
            assertEquals(false, values.get(key), key);
        }
    }
}
