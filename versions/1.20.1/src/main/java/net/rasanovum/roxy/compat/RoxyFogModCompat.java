package net.rasanovum.roxy.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraftforge.fml.loading.LoadingModList;
import org.slf4j.LoggerFactory;

public final class RoxyFogModCompat {
    private static Accessors accessors;
    private static boolean attempted;

    private RoxyFogModCompat() {}

    public static boolean supportedModPresent() {
        var mods = LoadingModList.get();
        return mods != null && mods.getModFileById("fog") != null;
    }

    public static boolean fogHorizonActive() {
        return fogActive();
    }

    public static boolean fogActive() {
        if (!supportedModPresent()) return false;
        if (!attempted) {
            attempted = true;
            try {
                ClassLoader loader = Thread.currentThread().getContextClassLoader();
                Class<?> config = Class.forName("dev.imb11.fog.config.FogConfig", false, loader);
                Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft", false, loader);
                accessors = new Accessors(config.getMethod("getInstance"), config.getField("disableMod"),
                        config.getField("disabledDimensions"), config.getField("disableRaininessEffect"),
                        minecraft.getMethod("getInstance"), minecraft.getField("level"));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                LoggerFactory.getLogger("Roxy").warn("Fog compatibility API is unavailable", exception);
            }
        }
        if (accessors == null) return false;
        try {
            Object config = accessors.config.invoke(null);
            Object level = accessors.level.get(accessors.minecraft.invoke(null));
            if (config == null || level == null || accessors.disabled.getBoolean(config)) return false;
            Object key = level.getClass().getMethod("dimension").invoke(level);
            Object location = key.getClass().getMethod("location").invoke(key);
            return !((List<?>) accessors.disabledDimensions.get(config)).contains(location.toString());
        } catch (ReflectiveOperationException | RuntimeException exception) {
            LoggerFactory.getLogger("Roxy").warn("Fog compatibility API failed; retaining event-based fog", exception);
            accessors = null;
            return false;
        }
    }

    public static float weatherProgress(float partialTick, float progress) {
        if (accessors == null) return progress;
        try {
            Object config = accessors.config.invoke(null);
            return accessors.disableRaininess.getBoolean(config) ? 0 : progress;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            LoggerFactory.getLogger("Roxy").warn("Fog weather API failed; using Minecraft weather", exception);
            return progress;
        }
    }

    private record Accessors(Method config, Field disabled, Field disabledDimensions, Field disableRaininess,
                             Method minecraft, Field level) {}
}
