package net.rasanovum.roxy.fog;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class RoxyFogConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile Settings settings;

    private RoxyFogConfig() {}

    public static Settings get() {
        Settings cached = settings;
        if (cached != null) return cached;
        synchronized (RoxyFogConfig.class) {
            cached = settings;
            if (cached == null) {
                cached = read(FMLPaths.CONFIGDIR.get().resolve("roxy-fog.json"));
                settings = cached;
            }
            return cached;
        }
    }

    public static Settings read(Path path) {
        if (!Files.isRegularFile(path)) return new Settings();
        try (var reader = Files.newBufferedReader(path)) {
            Settings result = GSON.fromJson(reader, Settings.class);
            if (result == null) return new Settings();
            result.normalize();
            return result;
        } catch (IOException | RuntimeException exception) {
            org.slf4j.LoggerFactory.getLogger("Roxy").warn("Unable to read Roxy fog options; using defaults", exception);
            return new Settings();
        }
    }

    public static synchronized void save() {
        write(FMLPaths.CONFIGDIR.get().resolve("roxy-fog.json"), get());
    }

    public static void write(Path path, Settings value) {
        value.normalize();
        Path temporary = null;
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
            temporary = Files.createTempFile(path.toAbsolutePath().getParent(), "roxy-fog-", ".tmp");
            Files.writeString(temporary, GSON.toJson(value));
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save Roxy fog options", exception);
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
            }
        }
    }

    public static final class Settings {
        public static final int DEFAULT_START_CHUNKS = 12;
        public static final int DEFAULT_WEATHER_ROLL_IN = 25;
        public static final int DEFAULT_TERRAIN_START = 192;
        public static final int DEFAULT_TERRAIN_END = 1024;
        public boolean automatic = true;
        public int start = DEFAULT_START_CHUNKS * 16;
        public int weatherRollIn = DEFAULT_WEATHER_ROLL_IN;
        public boolean terrainEnabled = true;
        public int terrainStart = DEFAULT_TERRAIN_START;
        public int terrainEnd = DEFAULT_TERRAIN_END;
        public boolean dimensionDenseFog = true;

        public void normalize() {
            start = Math.max(0, Math.min(8176, start)) / 16 * 16;
            weatherRollIn = Math.max(0, Math.min(100, weatherRollIn));
            terrainStart = Math.max(0, Math.min(32752, terrainStart)) / 16 * 16;
            terrainEnd = Math.max(16, Math.min(32768, terrainEnd)) / 16 * 16;
            if (terrainStart >= terrainEnd) terrainStart = terrainEnd - 16;
        }

        public float computeStart(float voxyDistance) {
            return Math.max(0.0F, Math.min(start, voxyDistance - Math.min(16.0F, voxyDistance)));
        }

        public RoxyFogRange applyDimensionDenseFog(float startDistance, float endDistance, boolean denseDimensionFog) {
            if (!Float.isFinite(startDistance) || !Float.isFinite(endDistance) || endDistance <= 0.0F) return null;
            float clampedStart = Math.max(0.0F, Math.min(startDistance, endDistance - Math.min(16.0F, endDistance)));
            if (!denseDimensionFog || !dimensionDenseFog) {
                return endDistance > clampedStart ? new RoxyFogRange(clampedStart, endDistance) : null;
            }
            float denseEnd = Math.max(16.0F, endDistance * 0.5F);
            float denseStart = Math.max(0.0F, Math.min(clampedStart * 0.5F, denseEnd - Math.min(16.0F, denseEnd)));
            return denseEnd > denseStart ? new RoxyFogRange(denseStart, denseEnd) : null;
        }

        public RoxyFogRange apply(RoxyFogRange range, float voxyDistance) {
            if (range == null || !Float.isFinite(voxyDistance) || voxyDistance <= 0
                    || !Float.isFinite(range.end()) || range.end() <= 0) return range;
            float fogEnd = Math.min(range.end(), voxyDistance);
            float maxStart = Math.max(0.0F, fogEnd - Math.min(16.0F, fogEnd));
            float fogStart = Math.min(Math.max(0, start), maxStart);
            return new RoxyFogRange(fogStart, fogEnd);
        }
    }
}
