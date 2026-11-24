package net.rasanovum.roxy.core;

import java.nio.file.Path;

public final class RoxyBootstrapState {
    public enum Status {
        UNINITIALIZED,
        SEARCHING,
        MISSING_VOXY,
        UNSUPPORTED_MC_26_1_2,
        PATCHED,
        INITIALIZED,
        FAILED
    }

    private static volatile Status status = Status.UNINITIALIZED;
    private static volatile Path roxyModsDir;
    private static volatile Path originalVoxyJar;
    private static volatile RoxyVoxyPatcher.PatchedVoxyBundle bundle;
    private static volatile String detail = "";
    private static volatile Throwable failure;

    private RoxyBootstrapState() {
    }

    public static void markSearching(Path modsDir) {
        roxyModsDir = modsDir;
        status = Status.SEARCHING;
        detail = "";
        failure = null;
    }

    public static void markMissing(Path modsDir) {
        roxyModsDir = modsDir;
        originalVoxyJar = null;
        bundle = null;
        status = Status.MISSING_VOXY;
        detail = modsDir == null ? "mods/roxy" : modsDir.toString();
    }

    public static void markUnsupported2612(Path voxyJar, Path modsDir) {
        roxyModsDir = modsDir;
        originalVoxyJar = voxyJar;
        bundle = null;
        status = Status.UNSUPPORTED_MC_26_1_2;
        detail = voxyJar == null ? "" : voxyJar.getFileName().toString();
    }

    public static void markPatched(Path voxyJar, Path modsDir, RoxyVoxyPatcher.PatchedVoxyBundle patchedBundle) {
        roxyModsDir = modsDir;
        originalVoxyJar = voxyJar;
        bundle = patchedBundle;
        status = Status.PATCHED;
        detail = patchedBundle.descriptor().version() + (patchedBundle.cacheHit() ? " (cached)" : " (patched)");
    }

    public static void markInitialized() {
        if (status == Status.PATCHED) {
            status = Status.INITIALIZED;
        }
    }

    public static void markFailed(Throwable error) {
        failure = error;
        status = Status.FAILED;
        detail = error == null ? "unknown error" : error.getClass().getSimpleName() + ": " + error.getMessage();
    }

    public static Status status() {
        return status;
    }

    public static boolean isVoxyLoaded() {
        return bundle != null && (status == Status.PATCHED || status == Status.INITIALIZED);
    }

    public static Path roxyModsDir() {
        return roxyModsDir;
    }

    public static Path originalVoxyJar() {
        return originalVoxyJar;
    }

    public static RoxyVoxyPatcher.PatchedVoxyBundle bundle() {
        return bundle;
    }

    public static Throwable failure() {
        return failure;
    }

    public static String crashSummary() {
        return switch (status) {
            case UNINITIALIZED -> "not started";
            case SEARCHING -> "searching for Voxy jar";
            case MISSING_VOXY -> "Voxy jar not found in " + detail;
            case UNSUPPORTED_MC_26_1_2 -> "skipped unsupported Minecraft 26.1.2 Voxy jar (" + detail + ")";
            case PATCHED -> "Voxy " + detail + " patched and injected";
            case INITIALIZED -> "Voxy " + detail + " initialized";
            case FAILED -> "failed (" + detail + ")";
        };
    }
}
