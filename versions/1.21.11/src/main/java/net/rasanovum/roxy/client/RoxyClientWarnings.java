package net.rasanovum.roxy.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.rasanovum.roxy.loader.RoxyMacOSGraphics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RoxyClientWarnings {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    static final String GLA_URL = "https://modrinth.com/mod/gla";
    private static boolean shownThisSession;

    private RoxyClientWarnings() {
    }

    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (shownThisSession || !(event.getNewScreen() instanceof TitleScreen titleScreen)) return;
        List<Warning> warnings = detectWarnings();
        if (warnings.isEmpty()) return;

        String version = currentVersion();
        Set<String> dismissed = dismissedWarningIds(version);
        warnings.removeIf(warning -> dismissed.contains(warning.id()));
        if (warnings.isEmpty()) return;
        shownThisSession = true;
        event.setNewScreen(new RoxyWarningScreen(titleScreen, warnings, version));
    }

    static void dismiss(String version, List<Warning> warnings) {
        Path stateFile = stateFile();
        Path tempFile = null;
        try {
            Path parent = stateFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            JsonObject json = new JsonObject();
            json.addProperty("dismissed_version", version);
            Set<String> ids = new HashSet<>(dismissedWarningIds(version));
            warnings.forEach(warning -> ids.add(warning.id()));
            JsonArray dismissed = new JsonArray();
            ids.stream().sorted().forEach(dismissed::add);
            json.add("dismissed_warning_ids", dismissed);
            tempFile = Files.createTempFile(parent, "roxy-warning-screen-", ".tmp");
            Files.writeString(tempFile, json.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(tempFile, stateFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(tempFile, stateFile, StandardCopyOption.REPLACE_EXISTING);
            }
            tempFile = null;
        } catch (IOException exception) {
            LOGGER.warn("Unable to save Roxy warning screen dismissal state", exception);
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static List<Warning> detectWarnings() {
        List<Warning> warnings = new ArrayList<>();
        Warning macWarning = macOSWarning(RoxyMacOSGraphics.startupStatus());
        if (macWarning != null) warnings.add(macWarning);
        return warnings;
    }

    private static Warning macOSWarning(RoxyMacOSGraphics.StartupStatus status) {
        String id = status.warningId();
        if (id == null) return null;
        String architecture = status.architecture() == null || status.architecture().isBlank() ? "unknown" : status.architecture();
        String osVersion = status.osVersion() == null || status.osVersion().isBlank() ? "unknown" : status.osVersion();
        String renderer = status.renderer() == null || status.renderer().isBlank() ? "unknown" : status.renderer();
        String openGlVersion = status.openGlVersion() == null || status.openGlVersion().isBlank() ? "unknown" : status.openGlVersion();
        String title = switch (id) {
            case "macos-conflicting-graphics" -> "Conflicting macOS graphics setup detected";
            case "macos-startup-unverified" -> "macOS LOD startup could not be verified";
            default -> "macOS LOD rendering is unavailable";
        };
        String reason = switch (id) {
            case "macos-conflicting-graphics" -> "Both GLA and a legacy Zink/Mesa launcher wrapper were detected. "
                    + "Remove the legacy wrapper command (roxy-macos-launch.sh) and Mesa environment variables when using GLA.";
            case "macos-java-architecture" -> "This launch uses " + architecture
                    + " Java. Running Roxy with GLA on Apple Silicon requires native ARM64 Java 21.";
            case "macos-version-unsupported" -> "Detected macOS " + osVersion
                    + ". GLA requires macOS " + RoxyMacOSGraphics.MIN_GLA_MACOS_MAJOR + "."
                    + RoxyMacOSGraphics.MIN_GLA_MACOS_MINOR + " or later on Apple Silicon.";
            case "macos-unsupported-graphics" -> "Apple's built-in OpenGL 4.1 does not support Voxy LODs. "
                    + "Install the GLA mod (OpenGL 4.6 for macOS 15.4+ on Apple Silicon) in your mods folder.";
            case "macos-voxy-unavailable" -> "Voxy did not enable LOD rendering after its startup checks. "
                    + "Check logs/latest.log for the reason.";
            default -> "Roxy could not verify Voxy's completed startup checks. "
                    + "Check logs/latest.log for the startup failure.";
        };
        return new Warning(id,
                Component.literal(title).withStyle(ChatFormatting.YELLOW),
                Component.literal(reason + "\nDetected: " + renderer
                        + " / OpenGL " + openGlVersion + " / macOS " + osVersion + ".")
        );
    }

    private static String currentVersion() {
        ModList modList = ModList.get();
        if (modList != null) {
            String modVersion = modList.getModContainerById("roxy")
                    .map(container -> container.getModInfo().getVersion().toString())
                    .orElse(null);
            if (modVersion != null && !modVersion.isBlank()) {
                return modVersion;
            }
        }
        try {
            if (RoxyClientWarnings.class.getProtectionDomain().getCodeSource() != null) {
                Path source = Path.of(
                        RoxyClientWarnings.class.getProtectionDomain().getCodeSource().getLocation().toURI()
                );
                Path fileName = source.getFileName();
                if (fileName != null) {
                    String name = fileName.toString();
                    int marker = name.indexOf("-NeoForge-");
                    if (marker >= 0 && name.endsWith(".jar")) {
                        return name.substring(marker + "-NeoForge-".length(), name.length() - 4);
                    }
                }
            }
        } catch (URISyntaxException | RuntimeException ignored) {
        }
        return "development";
    }

    private static Path stateFile() {
        return FMLPaths.CONFIGDIR.get().resolve("roxy-warning-screen.json");
    }

    private static Set<String> dismissedWarningIds(String version) {
        Path stateFile = stateFile();
        if (!Files.isRegularFile(stateFile)) return Set.of();
        try (Reader reader = Files.newBufferedReader(stateFile, StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (!json.has("dismissed_version") || !version.equals(json.get("dismissed_version").getAsString())) {
                return Set.of();
            }
            if (!json.has("dismissed_warning_ids")) return Set.of();
            Set<String> ids = new HashSet<>();
            json.getAsJsonArray("dismissed_warning_ids").forEach(id -> ids.add(id.getAsString()));
            return Set.copyOf(ids);
        } catch (Exception ignored) {
            return Set.of();
        }
    }

    public record Warning(String id, Component title, Component tooltip) {
        public boolean glaLink() {
            return id.equals("macos-unsupported-graphics")
                    || id.equals("macos-version-unsupported")
                    || id.equals("macos-java-architecture");
        }
    }
}
