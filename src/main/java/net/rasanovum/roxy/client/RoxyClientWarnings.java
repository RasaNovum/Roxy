package net.rasanovum.roxy.client;

//? if fabric {
/*import com.google.gson.JsonArray;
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
*///?} else {
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
//? if forge {
/*import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
*///?} else {
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ScreenEvent;
//?}
//? if backport {
import net.rasanovum.roxy.compat.RoxyBetterFogCompat;
import net.rasanovum.roxy.util.RoxyGpuInfo;
//?}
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
//? if backport {
import java.util.Locale;
//?}
import java.util.Set;

public final class RoxyClientWarnings {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    static final String GLA_URL = "https://modrinth.com/mod/gla";
    //? if backport {
    private static final Set<String> LEGACY_WARNING_IDS = Set.of("environmental-fog", "amd-hyperz", "amd-flywheel");
    //?}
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
        //? if backport {
        if (environmentalFogEnabled() && !RoxyBetterFogCompat.available()) {
            warnings.add(new Warning(
                    "environmental-fog",
                    Component.literal("use_environmental_fog").withStyle(ChatFormatting.YELLOW)
                            .append(Component.literal(" set to ").withStyle(ChatFormatting.WHITE))
                            .append(Component.literal("true").withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(" in Voxy config!").withStyle(ChatFormatting.WHITE)),
                    Component.literal("This will cause no distant LoDs to render if enabled. Set this option to ")
                            .append(Component.literal("false").withStyle(ChatFormatting.GOLD))
                            //? if forge {
                            /*.append(Component.literal(" in config/voxy-config.json. Use the shader pack's fog controls with Oculus."))
                            *///?} else {
                            .append(Component.literal(" in config or in the Sodium video settings. Certain fog mods may allow you to re-enable this."))
                            //?}
            ));
        }
        RoxyGpuInfo.Driver driver = RoxyGpuInfo.current();
        boolean amdGpu = driver != null && driver.isAmd();
        if (RoxyGpuInfo.isLinuxMesaAmd(driver) && !amdNoHyperZEnabled()) {
            warnings.add(new Warning(
                    "amd-hyperz",
                    Component.literal("AMD GPU detected but no ").withStyle(ChatFormatting.WHITE)
                            .append(Component.literal("AMD_DEBUG=nohyperz").withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(" environment variable found!").withStyle(ChatFormatting.WHITE)),
                    Component.literal("AMD users, especially on older GPUs, will likely experience graphical issues with LOD rendering. Add the environment variable ")
                            .append(Component.literal("AMD_DEBUG=nohyperz").withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(" to resolve many of these issues."))
            ));
        }
        boolean createOrFlywheelPresent = ModList.get().isLoaded("create") || ModList.get().isLoaded("flywheel");
        String backendId = amdGpu && createOrFlywheelPresent ? flywheelBackendId() : null;
        if (shouldWarnAboutFlywheel(amdGpu, createOrFlywheelPresent, backendId)) {
            boolean indirectBackend = isIndirectBackend(backendId);
            warnings.add(new Warning(
                    "amd-flywheel",
                    indirectBackend
                            ? Component.literal("AMD GPU").withStyle(ChatFormatting.GOLD)
                                    .append(Component.literal(" detected with Flywheel's ").withStyle(ChatFormatting.WHITE))
                                    .append(Component.literal("Indirect").withStyle(ChatFormatting.YELLOW))
                                    .append(Component.literal(" backend!").withStyle(ChatFormatting.WHITE))
                            : Component.literal("AMD GPU & Flywheel compatibility warning").withStyle(ChatFormatting.YELLOW),
                    Component.literal("Users with AMD GPUs may encounter Flywheel rendering issues when using the ")
                            .append(Component.literal("Indirect").withStyle(ChatFormatting.YELLOW))
                            .append(Component.literal(" backend alongside Roxy. Use the "))
                            .append(Component.literal("Instancing").withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(" backend instead to avoid these issues."))
            ));
        }
        //?}
        return warnings;
    }

    private static Warning macOSWarning(RoxyMacOSGraphics.StartupStatus status) {
        String id = status.warningId();
        if (id == null) return null;
        String architecture = status.architecture() == null || status.architecture().isBlank() ? "unknown" : status.architecture();
        String osVersion = status.osVersion() == null || status.osVersion().isBlank() ? "unknown" : status.osVersion();
        String renderer = status.renderer() == null || status.renderer().isBlank() ? "unknown" : status.renderer();
        String openGlVersion = status.openGlVersion() == null || status.openGlVersion().isBlank() ? "unknown" : status.openGlVersion();
        //? if <=1.20.1 {
        /*String javaRequirement = "Java 17+";
        *///?} else {
        String javaRequirement = "Java 21";
        //?}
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
        return new Warning(id,
                Component.literal(title).withStyle(ChatFormatting.YELLOW),
                Component.literal(reason + "\nDetected: " + renderer
                        + " / OpenGL " + openGlVersion + " / macOS " + osVersion + ".")
        );
    }

    //? if backport {
    static boolean shouldWarnAboutFlywheel(boolean amdGpu, boolean createOrFlywheelPresent, String backendId) {
        if (!amdGpu || !createOrFlywheelPresent) return false;
        return backendId == null || backendId.isBlank() || isIndirectBackend(backendId);
    }

    private static boolean isIndirectBackend(String backendId) {
        if (backendId == null || backendId.isBlank()) return false;
        String normalized = backendId.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("indirect") || normalized.endsWith(":indirect");
    }

    private static String flywheelBackendId() {
        try {
            Class<?> configClass = Class.forName("dev.engine_room.flywheel.impl.FlwConfig");
            Object config = configClass.getField("INSTANCE").get(null);
            Object backend = configClass.getMethod("backend").invoke(config);
            if (backend == null) return null;

            Class<?> backendClass = Class.forName("dev.engine_room.flywheel.api.backend.Backend");
            Object registry = backendClass.getField("REGISTRY").get(null);
            Class<?> registryClass = Class.forName("dev.engine_room.flywheel.api.registry.IdRegistry");
            Object id = registryClass.getMethod("getId", Object.class).invoke(registry, backend);
            return id == null ? null : id.toString();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static boolean environmentalFogEnabled() {
        Path config = FMLPaths.CONFIGDIR.get().resolve("voxy-config.json");
        if (!Files.isRegularFile(config)) return false;
        try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            return json.has("use_environmental_fog") && json.get("use_environmental_fog").getAsBoolean();
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean amdNoHyperZEnabled() {
        String value = System.getenv("AMD_DEBUG");
        return value != null && value.toLowerCase(Locale.ROOT).contains("nohyperz");
    }
    //?}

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
                    //? if forge {
                    /*String loaderTag = "-Forge-";
                    *///?} else {
                    String loaderTag = "-NeoForge-";
                    //?}
                    int marker = name.indexOf(loaderTag);
                    if (marker >= 0 && name.endsWith(".jar")) {
                        return name.substring(marker + loaderTag.length(), name.length() - 4);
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
            return dismissedWarningIds(json, version);
        } catch (Exception ignored) {
            return Set.of();
        }
    }

    private static Set<String> dismissedWarningIds(JsonObject json, String version) {
        if (!json.has("dismissed_version") || !version.equals(json.get("dismissed_version").getAsString())) {
            return Set.of();
        }
        //? if backport {
        if (!json.has("dismissed_warning_ids")) return LEGACY_WARNING_IDS;
        //?} else {
        /*if (!json.has("dismissed_warning_ids")) return Set.of();
        *///?}
        Set<String> ids = new HashSet<>();
        json.getAsJsonArray("dismissed_warning_ids").forEach(id -> ids.add(id.getAsString()));
        return Set.copyOf(ids);
    }

    public record Warning(String id, Component title, Component tooltip) {
        public boolean glaLink() {
            return id.equals("macos-unsupported-graphics")
                    || id.equals("macos-version-unsupported")
                    || id.equals("macos-java-architecture");
        }
    }
}
//?}
