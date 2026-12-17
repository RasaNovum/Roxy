package net.rasanovum.roxy.fog;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraftforge.fml.loading.FMLPaths;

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
            Path parent = path.toAbsolutePath().getParent();
            Files.createDirectories(parent);
            temporary = Files.createTempFile(parent, "roxy-fog-", ".tmp");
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
        public boolean enabled = true;
        public int start = 12 * 16;
        public int end = 64 * 16;
        public boolean dimensionDenseFog = true;

        public void normalize() {
            start = Math.max(0, Math.min(32752, start)) / 16 * 16;
            end = Math.max(16, Math.min(32768, end)) / 16 * 16;
            if (start >= end) start = end - 16;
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
    }
}
