package net.rasanovum.roxy.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.fabric.RoxyFabricTarget;
import net.rasanovum.roxy.loader.RoxyMacOSGraphics;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public final class RoxyClientWarnings {
    static final String GLA_URL = "https://modrinth.com/mod/gla";
    private static volatile boolean registered;
    private static volatile boolean shown;

    private RoxyClientWarnings() {
    }

    public static void register() {
        if (registered) return;
        registered = true;
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (shown || !(screen instanceof TitleScreen)) return;
            RoxyBootstrapState.Status status = RoxyBootstrapState.status();
            if (status == RoxyBootstrapState.Status.MISSING_VOXY
                    || status == RoxyBootstrapState.Status.UNSUPPORTED_MC_26_1_2) {
                shown = true;
                client.setScreen(new RoxyWarningScreen(screen, RoxyBootstrapState.roxyModsDir(), status));
                return;
            }
            MacWarning macWarning = macOSWarning(RoxyMacOSGraphics.startupStatus());
            if (macWarning == null) return;
            String version = currentVersion();
            if (dismissedWarningIds(version).contains(macWarning.id())) return;
            shown = true;
            client.setScreen(new RoxyMacOSWarningScreen(screen, macWarning, version));
        });
    }

    static void dismissMacWarning(String version, String warningId) {
        try {
            Path stateFile = stateFile();
            Path parent = stateFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            JsonObject json = new JsonObject();
            json.addProperty("dismissed_version", version);
            Set<String> ids = new HashSet<>(dismissedWarningIds(version));
            ids.add(warningId);
            JsonArray dismissed = new JsonArray();
            ids.stream().sorted().forEach(dismissed::add);
            json.add("dismissed_warning_ids", dismissed);
            Files.writeString(stateFile, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private static MacWarning macOSWarning(RoxyMacOSGraphics.StartupStatus status) {
        String id = status.warningId();
        if (id == null) return null;
        String architecture = status.architecture() == null || status.architecture().isBlank() ? "unknown" : status.architecture();
        String osVersion = status.osVersion() == null || status.osVersion().isBlank() ? "unknown" : status.osVersion();
        String renderer = status.renderer() == null || status.renderer().isBlank() ? "unknown" : status.renderer();
        String openGlVersion = status.openGlVersion() == null || status.openGlVersion().isBlank() ? "unknown" : status.openGlVersion();
        String javaRequirement = "1.20.1".equals(RoxyFabricTarget.mcVersion()) ? "Java 17+" : "Java 21";
        String title = switch (id) {
            case "macos-conflicting-graphics" -> "Conflicting macOS graphics setup detected";
            case "macos-startup-unverified" -> "macOS LOD startup could not be verified";
            default -> "macOS LOD rendering is unavailable";
        };
        String reason = switch (id) {
            case "macos-conflicting-graphics" -> "Both GLA and a legacy Zink/Mesa launcher wrapper were detected. "
                    + "Remove the legacy wrapper command (roxy-macos-launch.sh) and Mesa environment variables when using GLA.";
            case "macos-java-architecture" -> "This launch uses " + architecture
                    + " Java. Running Roxy with GLA on Apple Silicon requires native ARM64 " + javaRequirement + ".";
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
        return new MacWarning(id,
                Component.literal(title).withStyle(ChatFormatting.YELLOW),
                Component.literal(reason + "\nDetected: " + renderer
                        + " / OpenGL " + openGlVersion + " / macOS " + osVersion + ".")
        );
    }

    private static String currentVersion() {
        return FabricLoader.getInstance().getModContainer("roxy")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("development");
    }

    private static Path stateFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("roxy-warning-screen.json");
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

    public record MacWarning(String id, Component title, Component tooltip) {
        public boolean glaLink() {
            return id.equals("macos-unsupported-graphics")
                    || id.equals("macos-version-unsupported")
                    || id.equals("macos-java-architecture");
        }
    }
}
