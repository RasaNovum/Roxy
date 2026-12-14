package net.rasanovum.roxy.client;

import net.minecraft.client.Minecraft;
import net.rasanovum.roxy.compat.RoxyVoxyRendererReloadCompat;
import net.rasanovum.roxy.patch.RoxyVoxyRenderPatch;

import java.util.Set;

public final class RoxyVoxyOptions {
    private RoxyVoxyOptions() {
    }

    public static void applyChanges(Object config, Set<String> modified) throws ReflectiveOperationException {
        Minecraft minecraft = Minecraft.getInstance();
        ClassLoader loader = RoxyVoxyOptions.class.getClassLoader();
        Class<?> common = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false, loader);
        Object instance = common.getMethod("getInstance").invoke(null);
        boolean enabledChanged = modified.contains("enabled");
        boolean enabled = config.getClass().getField("enabled").getBoolean(config);
        if (enabledChanged && !enabled) {
            RoxyVoxyRenderPatch.prepareFullInstanceReload();
            if (minecraft.levelRenderer != null) {
                minecraft.levelRenderer.getClass().getMethod("voxy$shutdownRenderer").invoke(minecraft.levelRenderer);
            }
            common.getMethod("shutdownInstance").invoke(null);
            instance = null;
        } else if (enabledChanged && enabled && instance == null) {
            Class<?> session = Class.forName("me.cortex.voxy.client.ClientSessionEvents", false, loader);
            if (session.getField("inSession").getBoolean(null)) {
                common.getMethod("createInstance").invoke(null);
                instance = common.getMethod("getInstance").invoke(null);
            }
        }
        if (instance != null && (modified.contains("serviceThreads") || modified.contains("dontUseSodiumBuilderThreads"))) {
            instance.getClass().getMethod("updateDedicatedThreads").invoke(instance);
        }
        if (!enabledChanged && modified.contains("enableRendering") && minecraft.levelRenderer != null) {
            boolean rendering = config.getClass().getField("enableRendering").getBoolean(config);
            if (!enabled || !rendering) {
                minecraft.levelRenderer.getClass().getMethod("voxy$shutdownRenderer").invoke(minecraft.levelRenderer);
            } else if (minecraft.level != null && instance != null) {
                Class<?> bridge = Class.forName("me.cortex.voxy.client.core.IGetVoxyRenderSystem", false, loader);
                if (bridge.getMethod("getNullable").invoke(null) == null) {
                    minecraft.levelRenderer.getClass().getMethod("voxy$createRenderer").invoke(minecraft.levelRenderer);
                }
            }
        }
        boolean reloadRenderer = enabledChanged
                || modified.contains("dontUseSodiumBuilderThreads")
                || modified.contains("ssaoMode");
        if (minecraft.level != null && reloadRenderer) {
            RoxyVoxyRendererReloadCompat.invokeImmediateVoxyReload(minecraft.levelRenderer);
        } else if (minecraft.level != null && modified.contains("sectionRenderDistance")) {
            Class<?> bridge = Class.forName("me.cortex.voxy.client.core.IGetVoxyRenderSystem", false, loader);
            Object renderer = bridge.getMethod("getNullable").invoke(null);
            if (renderer != null) {
                float distance = config.getClass().getField("sectionRenderDistance").getFloat(config);
                renderer.getClass().getMethod("setRenderDistance", float.class).invoke(renderer, distance);
            }
        }
        if (enabledChanged || modified.contains("enableRendering")) {
            Class.forName("me.cortex.voxy.client.core.util.IrisUtil", false, loader).getMethod("reload").invoke(null);
        }
    }
}
