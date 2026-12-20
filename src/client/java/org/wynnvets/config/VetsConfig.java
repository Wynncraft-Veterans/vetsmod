package org.wynnvets.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import org.wynnvets.logging.VetsLogger;

/**
 * The store behind every setting and the small state vetsmod keeps between sessions. Values are
 * held in four maps by type (boolean, long, string, tri-state) and saved as one flat JSON object
 * in {@code vetsmod/storage/config.json}. {@link VetsConfigKeys} names the keys,
 * {@link VetsConfigSchema} says which ones {@code /wv config} sets, and
 * {@link VetsConfigDefaults} holds the defaults.
 *
 * <p>Every setter saves the file before it returns, and works from any thread. A setter stores
 * nothing and returns {@code false} for a key that has no default in the map of its type. None
 * checks the value; the caller does.</p>
 */
public final class VetsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE =
            FabricLoader.getInstance().getGameDir().resolve("vetsmod/storage/config.json");

    // Store configuration values by type
    private static final Map<String, Boolean> config = new ConcurrentHashMap<>();
    private static final Map<String, Long> longConfig = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> triStateConfig =
            Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, String> stringConfig = new ConcurrentHashMap<>();

    static {
        VetsConfigDefaults.seed(config, longConfig, triStateConfig, stringConfig);
    }

    private VetsConfig() {}

    /** The value of a boolean key, or {@code false} if there is no such key. */
    public static boolean get(String key) {
        return config.getOrDefault(key, false);
    }

    /** Sets a boolean key and saves; {@code false} if there is no such key. */
    public static boolean set(String key, boolean value) {
        if (config.containsKey(key)) {
            config.put(key, value);
            save();
            return true;
        }
        return false;
    }

    /** The value of a tri-state key; {@code null} means unset, or no such key. */
    public static Boolean getTriState(String key) {
        if (!triStateConfig.containsKey(key)) return null;
        return triStateConfig.get(key);
    }

    /** Sets a tri-state key, or unsets it with {@code null}, and saves. */
    public static boolean setTriState(String key, Boolean value) {
        if (!triStateConfig.containsKey(key)) return false;
        triStateConfig.put(key, value);
        save();
        return true;
    }

    /** The value of a long key, or 0 if there is no such key. */
    public static long getLong(String key) {
        return longConfig.getOrDefault(key, 0L);
    }

    /** Sets a long key and saves; {@code false} if there is no such key. */
    public static boolean setLong(String key, long value) {
        if (longConfig.containsKey(key)) {
            longConfig.put(key, value);
            save();
            return true;
        }
        return false;
    }

    /**
     * Adds a boolean key declared outside {@link VetsConfigKeys}, such as a debug key. Call it
     * before {@link #load()}, which reads only the keys it already knows. Does nothing if the key
     * is there already.
     */
    public static void registerDefault(String key, boolean defaultValue) {
        config.putIfAbsent(key, defaultValue);
    }

    /** The value of a string key, or {@code null} if there is no such key. */
    public static String getString(String key) {
        return stringConfig.get(key);
    }

    /** Sets a string key and saves; {@code false} if there is no such key. */
    public static boolean setString(String key, String value) {
        if (!stringConfig.containsKey(key)) return false;
        stringConfig.put(key, value);
        save();
        return true;
    }

    /**
     * Reads the file over the defaults, or creates it when there is none. Called once, while the
     * mod initialises. A value of the wrong type is ignored, so its key keeps the default.
     *
     * <p>A file that can't be parsed (malformed JSON, an out-of-range number, bytes that aren't
     * UTF-8) never stops the game from starting: it is logged at warn, moved aside as
     * {@code config.json.bad-<epoch>}, and the defaults are used. So the player's settings and
     * stored {@code /unlock} key are lost until that file is repaired and moved back.</p>
     */
    public static void load() {
        if (!Files.exists(CONFIG_FILE)) {
            VetsLogger.debug("Config file not found, creating with defaults");
            save();
            return;
        }

        try {
            String json = Files.readString(CONFIG_FILE);
            VetsLogger.debug("Loading config from: {}", CONFIG_FILE);
            JsonObject loadedConfig = GSON.fromJson(json, JsonObject.class);

            if (loadedConfig != null) {
                for (String key : config.keySet()) {
                    JsonElement element = loadedConfig.get(key);
                    if (element != null
                            && element.isJsonPrimitive()
                            && element.getAsJsonPrimitive().isBoolean()) {
                        boolean value = element.getAsBoolean();
                        config.put(key, value);
                        VetsLogger.debug("Config: {} = {}", key, value);
                    }
                }

                for (String key : longConfig.keySet()) {
                    JsonElement element = loadedConfig.get(key);
                    if (element != null
                            && element.isJsonPrimitive()
                            && element.getAsJsonPrimitive().isNumber()) {
                        long value = element.getAsLong();
                        longConfig.put(key, value);
                        VetsLogger.debug("Config: {} = {}", key, value);
                    }
                }

                // Absent or null in the JSON means unset.
                for (String key : triStateConfig.keySet()) {
                    JsonElement element = loadedConfig.get(key);
                    if (element != null
                            && element.isJsonPrimitive()
                            && element.getAsJsonPrimitive().isBoolean()) {
                        Boolean value = element.getAsBoolean();
                        triStateConfig.put(key, value);
                        VetsLogger.debug("Config: {} = {}", key, value);
                    } else {
                        triStateConfig.put(key, null);
                        VetsLogger.debug("Config: {} = default", key);
                    }
                }

                for (String key : stringConfig.keySet()) {
                    JsonElement element = loadedConfig.get(key);
                    if (element != null
                            && element.isJsonPrimitive()
                            && element.getAsJsonPrimitive().isString()) {
                        String value = element.getAsString();
                        stringConfig.put(key, value);
                        VetsLogger.debug("Config: {} = {}", key, value);
                    }
                }

                VetsLogger.debug("Configuration loaded");
            }
        } catch (RuntimeException | CharacterCodingException e) {
            // Move it aside before any setter's save() can overwrite it. Keys already applied
            // keep the file's value.
            VetsLogger.warn(
                    "Config file {} could not be read ({}); using defaults",
                    CONFIG_FILE,
                    e.toString());
            quarantineBadConfig();
        } catch (IOException e) {
            VetsLogger.warn("Failed to load config: {}", e.getMessage());
        }
    }

    private static void quarantineBadConfig() {
        Path aside = CONFIG_FILE.resolveSibling("config.json.bad-" + System.currentTimeMillis());
        try {
            Files.move(CONFIG_FILE, aside);
            VetsLogger.warn("Moved the unreadable config file to {}", aside);
        } catch (IOException | RuntimeException e) {
            VetsLogger.warn("Could not move the unreadable config file aside: {}", e.toString());
        }
    }

    /**
     * Writes every value to {@code config.json}. Synchronized, so two threads' saves (setters run
     * on the client thread, the WebSocket thread and the pollers) can't interleave; and written to
     * a sibling {@code config.json.tmp} first, then moved over the file, atomically where the file
     * system allows, so a crash mid-write leaves the old file whole rather than a truncated one.
     */
    private static synchronized void save() {
        try {
            Files.createDirectories(CONFIG_FILE.getParent());

            JsonObject serialized = new JsonObject();
            for (Map.Entry<String, Boolean> entry : config.entrySet()) {
                serialized.addProperty(entry.getKey(), entry.getValue());
            }
            for (Map.Entry<String, Long> entry : longConfig.entrySet()) {
                serialized.addProperty(entry.getKey(), entry.getValue());
            }
            // A synchronizedMap: iterating it needs its own lock.
            synchronized (triStateConfig) {
                for (Map.Entry<String, Boolean> entry : triStateConfig.entrySet()) {
                    if (entry.getValue() != null) {
                        serialized.addProperty(entry.getKey(), entry.getValue());
                    }
                }
            }
            for (Map.Entry<String, String> entry : stringConfig.entrySet()) {
                serialized.addProperty(entry.getKey(), entry.getValue());
            }

            String json = GSON.toJson(serialized);
            Path tmp = CONFIG_FILE.resolveSibling("config.json.tmp");
            Files.writeString(tmp, json);
            try {
                Files.move(
                        tmp,
                        CONFIG_FILE,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, CONFIG_FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            VetsLogger.debug("Configuration saved");
        } catch (IOException e) {
            VetsLogger.warn("Failed to save config: {}", e.getMessage());
        }
    }
}
