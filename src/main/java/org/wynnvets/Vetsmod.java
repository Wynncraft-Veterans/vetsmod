package org.wynnvets;

import net.fabricmc.api.ModInitializer;
import org.wynnvets.logging.VetsLogger;

/**
 * Fabric's {@code main} entry point, and the holder of the mod id. It only logs a line: everything
 * vetsmod does is on the client, started from {@code VetsmodClient}.
 */
public class Vetsmod implements ModInitializer {
    public static final String MOD_ID = "vetsmod";

    @Override
    public void onInitialize() {
        VetsLogger.info("Common initializer loaded");
    }
}
