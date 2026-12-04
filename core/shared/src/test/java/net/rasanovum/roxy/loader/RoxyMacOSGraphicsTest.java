package net.rasanovum.roxy.loader;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RoxyMacOSGraphicsTest {
    @Test
    void detectsGlaBackendFromVersionString() {
        assertEquals(
                RoxyMacOSGraphics.GraphicsBackend.GLA,
                RoxyMacOSGraphics.detectBackend(
                        "Apple M1 Pro",
                        "4.6.0 Metal - 90.5 (gla 1.1.3)",
                        "",
                        "",
                        null,
                        false));
    }

    @Test
    void detectsGlaBackendFromLibraryNameOrClass() {
        assertEquals(
                RoxyMacOSGraphics.GraphicsBackend.GLA,
                RoxyMacOSGraphics.detectBackend(
                        "Apple M1 Pro",
                        "4.1 Metal - 90.5",
                        "/var/folders/libgla123.dylib",
                        "",
                        null,
                        false));
        assertEquals(
                RoxyMacOSGraphics.GraphicsBackend.GLA,
                RoxyMacOSGraphics.detectBackend(
                        "Apple M1 Pro",
                        "4.1 Metal - 90.5",
                        "",
                        "",
                        null,
                        true));
    }

    @Test
    void detectsZinkAndConflictBackends() {
        assertEquals(
                RoxyMacOSGraphics.GraphicsBackend.ZINK,
                RoxyMacOSGraphics.detectBackend(
                        "zink Vulkan 1.4(Apple M1 Pro)",
                        "4.6 (Core Profile) Mesa 26.1.0-devel",
                        "/tmp/libGL.dylib",
                        "/tmp/Roxy-macOS-compat/runtime/lib/libglfw.3.dylib",
                        "zink",
                        false));
        assertEquals(
                RoxyMacOSGraphics.GraphicsBackend.CONFLICT_ZINK_AND_GLA,
                RoxyMacOSGraphics.detectBackend(
                        "Apple M1 Pro",
                        "4.6.0 Metal - 90.5 (gla 1.1.3)",
                        "/var/folders/libgla123.dylib",
                        "/tmp/Roxy-macOS-compat/runtime/lib/libglfw.3.dylib",
                        "zink",
                        true));
    }

    @Test
    void detectsAppleNativeAndUnknownBackends() {
        assertEquals(
                RoxyMacOSGraphics.GraphicsBackend.APPLE_NATIVE,
                RoxyMacOSGraphics.detectBackend(
                        "Apple M1 Pro",
                        "4.1 Metal - 90.5",
                        "",
                        "",
                        null,
                        false));
        assertEquals(
                RoxyMacOSGraphics.GraphicsBackend.UNKNOWN,
                RoxyMacOSGraphics.detectBackend("", "", "", "", null, false));
    }

    @Test
    void parsesMacOsMinimumVersion() {
        assertFalse(RoxyMacOSGraphics.isMacOsVersionAtLeast("14.7.1", 15, 4));
        assertFalse(RoxyMacOSGraphics.isMacOsVersionAtLeast("15.3", 15, 4));
        assertFalse(RoxyMacOSGraphics.isMacOsVersionAtLeast("15.3.2", 15, 4));
        assertTrue(RoxyMacOSGraphics.isMacOsVersionAtLeast("15.4", 15, 4));
        assertTrue(RoxyMacOSGraphics.isMacOsVersionAtLeast("15.4.1", 15, 4));
        assertTrue(RoxyMacOSGraphics.isMacOsVersionAtLeast("16.0", 15, 4));
        assertTrue(RoxyMacOSGraphics.isMacOsVersionAtLeast("26.3.1", 15, 4));
        assertTrue(RoxyMacOSGraphics.isMacOsVersionAtLeast("", 15, 4));
        assertTrue(RoxyMacOSGraphics.isMacOsVersionAtLeast(null, 15, 4));
    }

    @Test
    void mapsStartupStatusToExpectedWarningIds() {
        assertNull(new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.AVAILABLE,
                "Mac OS X", "26.3.1", "aarch64", "Apple M1 Pro",
                "4.6.0 Metal - 90.5 (gla 1.1.3)", RoxyMacOSGraphics.GraphicsBackend.GLA).warningId());

        assertNull(new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.UNSUPPORTED_GRAPHICS,
                "Windows 11", "10.0", "amd64", "NVIDIA RTX 4090",
                "4.6.0", RoxyMacOSGraphics.GraphicsBackend.UNKNOWN).warningId());

        assertEquals("macos-conflicting-graphics", new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.AVAILABLE,
                "Mac OS X", "26.3.1", "aarch64", "Apple M1 Pro",
                "4.6.0 Metal - 90.5 (gla 1.1.3)", RoxyMacOSGraphics.GraphicsBackend.CONFLICT_ZINK_AND_GLA).warningId());

        assertEquals("macos-java-architecture", new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.UNSUPPORTED_GRAPHICS,
                "Mac OS X", "26.3.1", "x86_64", "Apple M1 Pro",
                "4.1 Metal - 90.5", RoxyMacOSGraphics.GraphicsBackend.APPLE_NATIVE).warningId());

        assertEquals("macos-version-unsupported", new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.UNSUPPORTED_GRAPHICS,
                "Mac OS X", "15.3.1", "aarch64", "Apple M1 Pro",
                "4.1 Metal - 89.4", RoxyMacOSGraphics.GraphicsBackend.APPLE_NATIVE).warningId());

        assertEquals("macos-unsupported-graphics", new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.UNSUPPORTED_GRAPHICS,
                "Mac OS X", "26.3.1", "aarch64", "Apple M1 Pro",
                "4.1 Metal - 90.5", RoxyMacOSGraphics.GraphicsBackend.APPLE_NATIVE).warningId());

        assertEquals("macos-voxy-unavailable", new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.VOXY_UNAVAILABLE,
                "Mac OS X", "26.3.1", "aarch64", "Apple M1 Pro",
                "4.6.0 Metal - 90.5 (gla 1.1.3)", RoxyMacOSGraphics.GraphicsBackend.GLA).warningId());

        assertEquals("macos-startup-unverified", new RoxyMacOSGraphics.StartupStatus(
                RoxyMacOSGraphics.StartupState.UNVERIFIED,
                "Mac OS X", "26.3.1", "aarch64", "Apple M1 Pro",
                "4.6.0 Metal - 90.5 (gla 1.1.3)", RoxyMacOSGraphics.GraphicsBackend.GLA).warningId());
    }
}
