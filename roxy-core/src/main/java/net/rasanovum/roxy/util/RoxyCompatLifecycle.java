package net.rasanovum.roxy.util;

import net.rasanovum.roxy.compat.RoxyLodEntityOcclusion;
import net.rasanovum.roxy.fog.RoxyVoxyFogPatch;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class RoxyCompatLifecycle {
    private static final List<Runnable> WORLD_UNLOAD_HOOKS = new CopyOnWriteArrayList<>();
    private static final List<Runnable> WORLD_CHANGE_HOOKS = new CopyOnWriteArrayList<>();
    private static final List<Runnable> RENDERER_SHUTDOWN_HOOKS = new CopyOnWriteArrayList<>();
    private static final List<Runnable> RESOURCE_RELOAD_HOOKS = new CopyOnWriteArrayList<>();

    private RoxyCompatLifecycle() {
    }

    public static void registerWorldUnloadHook(Runnable hook) {
        if (hook != null) WORLD_UNLOAD_HOOKS.add(hook);
    }

    public static void registerWorldChangeHook(Runnable hook) {
        if (hook != null) WORLD_CHANGE_HOOKS.add(hook);
    }

    public static void registerRendererShutdownHook(Runnable hook) {
        if (hook != null) RENDERER_SHUTDOWN_HOOKS.add(hook);
    }

    public static void registerResourceReloadHook(Runnable hook) {
        if (hook != null) RESOURCE_RELOAD_HOOKS.add(hook);
    }

    public static void onWorldUnload() {
        RoxyLodEntityOcclusion.reset();
        RoxyVoxyFogPatch.resetTerrainFogLifecycle();
        runAll(WORLD_UNLOAD_HOOKS);
    }

    public static void onWorldChange() {
        RoxyLodEntityOcclusion.reset();
        runAll(WORLD_CHANGE_HOOKS);
    }

    public static void onRendererShutdown() {
        RoxyLodEntityOcclusion.reset();
        RoxyVoxyFogPatch.resetTerrainFog();
        runAll(RENDERER_SHUTDOWN_HOOKS);
    }

    public static void onResourceReload() {
        runAll(RESOURCE_RELOAD_HOOKS);
    }

    private static void runAll(List<Runnable> hooks) {
        for (Runnable hook : hooks) {
            hook.run();
        }
    }
}
