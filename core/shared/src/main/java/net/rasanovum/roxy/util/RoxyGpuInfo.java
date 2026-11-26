package net.rasanovum.roxy.util;

import org.lwjgl.opengl.GL11;

import java.util.Locale;

public final class RoxyGpuInfo {
    private static volatile Driver cachedDriver;

    private RoxyGpuInfo() {
    }

    public static Driver current() {
        Driver cached = cachedDriver;
        if (cached != null) return cached;
        try {
            String vendor = GL11.glGetString(GL11.GL_VENDOR);
            String renderer = GL11.glGetString(GL11.GL_RENDERER);
            if (vendor == null && renderer == null) return null;
            Driver driver = new Driver(vendor == null ? "" : vendor, renderer == null ? "" : renderer);
            cachedDriver = driver;
            return driver;
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    public static boolean isAmd(String vendor, String renderer) {
        String vendorName = (vendor == null ? "" : vendor).toLowerCase(Locale.ROOT);
        String rendererName = (renderer == null ? "" : renderer).toLowerCase(Locale.ROOT);
        return vendorName.contains("advanced micro devices")
                || vendorName.startsWith("amd")
                || vendorName.startsWith("ati")
                || rendererName.contains("radeon")
                || rendererName.contains("amd ")
                || rendererName.contains("radeonsi");
    }

    public record Driver(String vendor, String renderer) {
    }
}
