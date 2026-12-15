package net.rasanovum.roxy.loader;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLCapabilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

public final class RoxyMacOSGraphics {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    public static final int MIN_GLA_MACOS_MAJOR = 15;
    public static final int MIN_GLA_MACOS_MINOR = 4;

    private static volatile StartupStatus startupStatus = new StartupStatus(
            StartupState.NOT_CHECKED,
            System.getProperty("os.name", ""),
            System.getProperty("os.version", ""),
            System.getProperty("os.arch", ""),
            "",
            "",
            GraphicsBackend.UNKNOWN);

    private RoxyMacOSGraphics() {
    }

    public static boolean canInitializeVoxy() {
        String os = System.getProperty("os.name", "");
        String osLower = os.toLowerCase(Locale.ROOT);
        if (!osLower.contains("mac") && !osLower.contains("darwin")) return true;

        String osVersion = System.getProperty("os.version", "");
        String architecture = System.getProperty("os.arch", "");
        GLCapabilities caps = GL.getCapabilities();
        String renderer = GL11.glGetString(GL11.GL_RENDERER);
        String version = GL11.glGetString(GL11.GL_VERSION);
        GraphicsBackend backend = detectBackend(
                renderer,
                version,
                System.getProperty("org.lwjgl.opengl.libname", ""),
                System.getProperty("org.lwjgl.glfw.libname", ""),
                System.getenv("MESA_LOADER_DRIVER_OVERRIDE"),
                isGlaClassPresent());

        LOGGER.info("macOS graphics: backend={}, renderer={}, OpenGL={}, macOS={}, JVM architecture={}",
                backend, renderer, version, osVersion, architecture);

        if (backend == GraphicsBackend.CONFLICT_ZINK_AND_GLA) {
            LOGGER.warn("Detected both GLA and a legacy Zink/Mesa wrapper configuration. "
                    + "Remove the legacy launcher wrapper command and Mesa environment variables when using GLA.");
        }

        boolean supported = caps.glDispatchComputeIndirect != 0
                && caps.glMultiDrawElementsIndirectCountARB != 0
                && caps.glCreateBuffers != 0 && caps.glNamedBufferStorage != 0
                && caps.glCreateTextures != 0 && caps.glTextureView != 0;
        startupStatus = new StartupStatus(
                supported ? StartupState.CHECKING_VOXY : StartupState.UNSUPPORTED_GRAPHICS,
                os, osVersion, architecture, renderer == null ? "" : renderer,
                version == null ? "" : version, backend);
        if (!supported) {
            if (!isMacOsVersionAtLeast(osVersion, MIN_GLA_MACOS_MAJOR, MIN_GLA_MACOS_MINOR)) {
                LOGGER.warn("Voxy rendering disabled: macOS {} is older than the macOS {}.{} requirement for GLA. "
                        + "Minecraft and Sodium can continue using this context.",
                        osVersion, MIN_GLA_MACOS_MAJOR, MIN_GLA_MACOS_MINOR);
            } else {
                LOGGER.warn("Voxy rendering disabled: this macOS OpenGL context lacks compute, "
                        + "GPU-counted indexed draws, or modern buffer/texture operations. "
                        + "Install GLA (OpenGL 4.6 for macOS 15.4+ on Apple Silicon) in your mods folder. "
                        + "Minecraft and Sodium can continue using this context.");
            }
        }
        return supported;
    }

    public static void onVoxyInitialized() {
        StartupStatus previous = startupStatus;
        if (previous.state() != StartupState.CHECKING_VOXY) return;
        StartupState result;
        try {
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            if (loader == null) loader = RoxyMacOSGraphics.class.getClassLoader();
            Class<?> common = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false, loader);
            boolean available = Boolean.TRUE.equals(common.getMethod("isAvailable").invoke(null));
            result = available ? StartupState.AVAILABLE : StartupState.VOXY_UNAVAILABLE;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            result = StartupState.UNVERIFIED;
            LOGGER.warn("Could not read Voxy's completed macOS startup status", exception);
        }
        startupStatus = new StartupStatus(
                result,
                previous.osName(),
                previous.osVersion(),
                previous.architecture(),
                previous.renderer(),
                previous.openGlVersion(),
                previous.backend());
        LOGGER.info("macOS Voxy startup status: {} (backend={})", result, previous.backend());
    }

    public static StartupStatus startupStatus() {
        return startupStatus;
    }

    public static GraphicsBackend detectBackend(
            String renderer,
            String openGlVersion,
            String openGlLibName,
            String glfwLibName,
            String mesaLoaderOverride,
            boolean glaClassPresent) {
        String normalizedRenderer = renderer == null ? "" : renderer.toLowerCase(Locale.ROOT);
        String normalizedVersion = openGlVersion == null ? "" : openGlVersion.toLowerCase(Locale.ROOT);
        String normalizedGlLib = openGlLibName == null ? "" : openGlLibName.toLowerCase(Locale.ROOT);
        String normalizedGlfwLib = glfwLibName == null ? "" : glfwLibName.toLowerCase(Locale.ROOT);
        String normalizedMesa = mesaLoaderOverride == null ? "" : mesaLoaderOverride.toLowerCase(Locale.ROOT);

        boolean glaActive = normalizedVersion.contains("(gla ")
                || normalizedGlLib.contains("libgla")
                || glaClassPresent;
        boolean zinkActive = normalizedMesa.equals("zink")
                || normalizedRenderer.contains("zink")
                || normalizedVersion.contains("mesa")
                || normalizedGlfwLib.contains("roxy-macos");

        if (glaActive && zinkActive) return GraphicsBackend.CONFLICT_ZINK_AND_GLA;
        if (glaActive) return GraphicsBackend.GLA;
        if (zinkActive) return GraphicsBackend.ZINK;
        if (!normalizedRenderer.isEmpty() || !normalizedVersion.isEmpty()) return GraphicsBackend.APPLE_NATIVE;
        return GraphicsBackend.UNKNOWN;
    }

    public static boolean isMacOsVersionAtLeast(String version, int requiredMajor, int requiredMinor) {
        if (version == null || version.isBlank()) return true;
        String[] parts = version.trim().split("\\.");
        if (parts.length == 0) return true;
        Integer major = parseLeadingInt(parts[0]);
        if (major == null) return true;
        if (major != requiredMajor) return major > requiredMajor;
        int minor = parts.length > 1 ? valueOrZero(parseLeadingInt(parts[1])) : 0;
        return minor >= requiredMinor;
    }

    private static Integer parseLeadingInt(String segment) {
        int end = 0;
        while (end < segment.length() && Character.isDigit(segment.charAt(end))) {
            end++;
        }
        if (end == 0) return null;
        try {
            return Integer.parseInt(segment.substring(0, end));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private static boolean isGlaClassPresent() {
        ClassLoader loader = RoxyMacOSGraphics.class.getClassLoader();
        if (loader != null && loader.getResource("dev/rdh/gla/GlaLoader.class") != null) return true;
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        return context != null && context.getResource("dev/rdh/gla/GlaLoader.class") != null;
    }

    public enum GraphicsBackend {
        UNKNOWN, APPLE_NATIVE, GLA, ZINK, CONFLICT_ZINK_AND_GLA
    }

    public enum StartupState {
        NOT_CHECKED, CHECKING_VOXY, UNSUPPORTED_GRAPHICS, VOXY_UNAVAILABLE, UNVERIFIED, AVAILABLE
    }

    public record StartupStatus(
            StartupState state,
            String osName,
            String osVersion,
            String architecture,
            String renderer,
            String openGlVersion,
            GraphicsBackend backend) {
        public boolean nativeArm64() {
            return architecture.equalsIgnoreCase("aarch64") || architecture.equalsIgnoreCase("arm64");
        }

        public boolean appleSilicon() {
            String os = osName == null ? "" : osName.toLowerCase(Locale.ROOT);
            if (!os.contains("mac") && !os.contains("darwin")) return false;
            return nativeArm64() || (renderer != null
                    && renderer.toLowerCase(Locale.ROOT).matches(".*apple m[0-9]+.*"));
        }

        public boolean supportsGlaMacOSVersion() {
            return isMacOsVersionAtLeast(osVersion, MIN_GLA_MACOS_MAJOR, MIN_GLA_MACOS_MINOR);
        }

        public String warningId() {
            if (!appleSilicon() || state == StartupState.NOT_CHECKED || state == StartupState.CHECKING_VOXY) {
                return null;
            }
            if (backend == GraphicsBackend.CONFLICT_ZINK_AND_GLA) return "macos-conflicting-graphics";
            if (!nativeArm64()) return "macos-java-architecture";
            if (!supportsGlaMacOSVersion() && state != StartupState.AVAILABLE) return "macos-version-unsupported";
            return switch (state) {
                case UNSUPPORTED_GRAPHICS -> "macos-unsupported-graphics";
                case VOXY_UNAVAILABLE -> "macos-voxy-unavailable";
                case UNVERIFIED -> "macos-startup-unverified";
                default -> null;
            };
        }
    }
}
