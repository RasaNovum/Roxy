package net.rasanovum.roxy.tfc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
//? if forge {
/*import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;
*///?} else {
import net.rasanovum.roxy.compat.RoxyCompatConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;
//?}

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class TfcCompatConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "roxy-tfc.json";
    private static volatile Settings settings;
    private static volatile Boolean tfcInstalled;

    private TfcCompatConfig() {}

    public static boolean installed() {
        Boolean cached = tfcInstalled;
        if (cached != null) return cached;
        try {
            LoadingModList mods = LoadingModList.get();
            if (mods == null) return false;
            boolean present = mods.getModFileById("tfc") != null;
            tfcInstalled = present;
            return present;
        } catch (RuntimeException | LinkageError ignored) {
            return false;
        }
    }

    public static Settings get() {
        Settings current = settings;
        if (current != null) return current;
        synchronized (TfcCompatConfig.class) {
            current = settings;
            if (current == null) {
                Path path = configPath();
                current = path == null ? new Settings() : read(path);
                settings = current;
            }
            return current;
        }
    }

    public static boolean enabled() {
        //? if forge {
        /*return installed() && get().enabled;
        *///?} else {
        return RoxyCompatConfig.tfcEnabled() && installed() && get().enabled;
        //?}
    }

    public static boolean showProgress() {
        return get().showProgress;
    }

    public static void setEnabled(boolean enabled) {
        get().enabled = enabled;
    }

    public static void setShowProgress(boolean showProgress) {
        get().showProgress = showProgress;
    }

    public static synchronized void save() {
        Path path = configPath();
        if (path != null) write(path, get());
    }

    public static Settings read(Path path) {
        if (path == null || !Files.isRegularFile(path)) return new Settings();
        try (var reader = Files.newBufferedReader(path)) {
            Settings result = GSON.fromJson(reader, Settings.class);
            return result == null ? new Settings() : result;
        } catch (IOException | RuntimeException exception) {
            org.slf4j.LoggerFactory.getLogger("Roxy")
                    .warn("Unable to read Roxy TFC compatibility options; using defaults", exception);
            return new Settings();
        }
    }

    public static void write(Path path, Settings value) {
        Path temporary = null;
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            temporary = Files.createTempFile(parent, "roxy-tfc-", ".tmp");
            Files.writeString(temporary, GSON.toJson(value));
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save Roxy TFC compatibility options", exception);
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
            }
        }
    }

    private static Path configPath() {
        Path configDir = FMLPaths.CONFIGDIR.get();
        return configDir == null ? null : configDir.resolve(FILE_NAME);
    }

    public static final class Settings {
        public volatile boolean enabled;
        public volatile boolean showProgress = true;
    }
}
