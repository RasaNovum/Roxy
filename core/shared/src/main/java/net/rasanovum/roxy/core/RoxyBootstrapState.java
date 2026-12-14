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

    private static final Snapshot INITIAL = new Snapshot(Status.UNINITIALIZED, null, null, null, "", null);
    private static volatile Snapshot snapshot = INITIAL;

    private RoxyBootstrapState() {
    }

    public static void markSearching(Path modsDir) {
        snapshot = new Snapshot(Status.SEARCHING, modsDir, null, null, "", null);
    }

    public static void markMissing(Path modsDir) {
        String detail = modsDir == null ? "mods/roxy" : modsDir.toString();
        snapshot = new Snapshot(Status.MISSING_VOXY, modsDir, null, null, detail, null);
    }

    public static void markUnsupported2612(Path voxyJar, Path modsDir) {
        Path fileName = voxyJar == null ? null : voxyJar.getFileName();
        String detail = fileName == null ? (voxyJar == null ? "" : voxyJar.toString()) : fileName.toString();
        snapshot = new Snapshot(Status.UNSUPPORTED_MC_26_1_2, modsDir, voxyJar, null, detail, null);
    }

    public static void markPatched(Path voxyJar, Path modsDir, RoxyVoxyPatcher.PatchedVoxyBundle patchedBundle) {
        String detail = patchedBundle.descriptor().version() + (patchedBundle.cacheHit() ? " (cached)" : " (patched)");
        snapshot = new Snapshot(Status.PATCHED, modsDir, voxyJar, patchedBundle, detail, null);
    }

    public static void markInitialized() {
        Snapshot current = snapshot;
        if (current.status == Status.PATCHED) {
            snapshot = new Snapshot(
                    Status.INITIALIZED,
                    current.roxyModsDir,
                    current.originalVoxyJar,
                    current.bundle,
                    current.detail,
                    current.failure
            );
        }
    }

    public static void markFailed(Throwable error) {
        Snapshot current = snapshot;
        String detail = error == null ? "unknown error" : error.getClass().getSimpleName() + ": " + error.getMessage();
        snapshot = new Snapshot(Status.FAILED, current.roxyModsDir, current.originalVoxyJar, null, detail, error);
    }

    public static Status status() {
        return snapshot.status;
    }

    public static boolean isVoxyLoaded() {
        Snapshot current = snapshot;
        return current.bundle != null && (current.status == Status.PATCHED || current.status == Status.INITIALIZED);
    }

    public static Path roxyModsDir() {
        return snapshot.roxyModsDir;
    }

    public static Path originalVoxyJar() {
        return snapshot.originalVoxyJar;
    }

    public static RoxyVoxyPatcher.PatchedVoxyBundle bundle() {
        return snapshot.bundle;
    }

    public static Throwable failure() {
        return snapshot.failure;
    }

    public static String crashSummary() {
        Snapshot current = snapshot;
        return switch (current.status) {
            case UNINITIALIZED -> "not started";
            case SEARCHING -> "searching for Voxy jar";
            case MISSING_VOXY -> "Voxy jar not found in " + current.detail;
            case UNSUPPORTED_MC_26_1_2 -> "skipped unsupported Minecraft 26.1.2 Voxy jar (" + current.detail + ")";
            case PATCHED -> "Voxy " + current.detail + " patched and injected";
            case INITIALIZED -> "Voxy " + current.detail + " initialized";
            case FAILED -> "failed (" + current.detail + ")";
        };
    }

    private record Snapshot(
            Status status,
            Path roxyModsDir,
            Path originalVoxyJar,
            RoxyVoxyPatcher.PatchedVoxyBundle bundle,
            String detail,
            Throwable failure
    ) {
    }
}
