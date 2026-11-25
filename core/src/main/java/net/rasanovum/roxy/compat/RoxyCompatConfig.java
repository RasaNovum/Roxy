package net.rasanovum.roxy.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.rasanovum.roxy.core.RoxyPlatform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class RoxyCompatConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile Options active;
    private static volatile Options pending;

    private RoxyCompatConfig() {
    }

    public static Options active() {
        Options cached = active;
        if (cached != null) return cached;
        synchronized (RoxyCompatConfig.class) {
            cached = active;
            if (cached == null) {
                Path dir = RoxyPlatform.configDir();
                cached = dir == null ? new Options() : read(dir.resolve("roxy-compat.json"));
                active = cached;
            }
            return cached;
        }
    }

    public static Options optionsForRestart() {
        Options cached = pending;
        if (cached != null) return cached;
        synchronized (RoxyCompatConfig.class) {
            cached = pending;
            if (cached == null) {
                cached = active().copy();
                pending = cached;
            }
            return cached;
        }
    }

    public static Options read(Path path) {
        if (path == null || !Files.isRegularFile(path)) return new Options();
        try (var reader = Files.newBufferedReader(path)) {
            JsonObject input = GSON.fromJson(reader, JsonObject.class);
            if (input == null) return new Options();
            Options result = new Options();
            result.terrainSlabs = readBoolean(input, "terrainSlabs", true);
            result.tfc = readBoolean(input, "tfc", false);
            result.copycats = readBoolean(input, "copycats", true);
            result.powerGrid = readBoolean(input, "powerGrid", true);
            return result;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("Unable to read Roxy compatibility config; using defaults", exception);
            return new Options();
        }
    }

    public static synchronized void save() {
        Path dir = RoxyPlatform.configDir();
        if (dir == null) return;
        write(dir.resolve("roxy-compat.json"), optionsForRestart());
    }

    public static void write(Path path, Options value) {
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), "roxy-compat-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) {
                GSON.toJson(value, writer);
            }
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            temporary = null;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("Unable to save Roxy compatibility config", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                }
            }
        }
    }

    public static boolean terrainSlabsEnabled() {
        return active().terrainSlabs;
    }

    public static boolean tfcEnabled() {
        return false;
    }

    public static boolean copycatsEnabled() {
        return active().copycats;
    }

    public static boolean powerGridEnabled() {
        return active().powerGrid;
    }

    private static boolean readBoolean(JsonObject object, String key, boolean fallback) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()
                ? element.getAsBoolean()
                : fallback;
    }

    public static final class Options {
        public boolean terrainSlabs = true;
        public boolean tfc = false;
        public boolean copycats = true;
        public boolean powerGrid = true;

        public Options copy() {
            Options copy = new Options();
            copy.terrainSlabs = terrainSlabs;
            copy.tfc = tfc;
            copy.copycats = copycats;
            copy.powerGrid = powerGrid;
            return copy;
        }
    }
}
