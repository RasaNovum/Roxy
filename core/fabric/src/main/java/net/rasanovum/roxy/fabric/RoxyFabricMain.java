package net.rasanovum.roxy.fabric;

import net.fabricmc.api.ModInitializer;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class RoxyFabricMain implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static volatile boolean voxyCommonInitialized;

    @Override
    public void onInitialize() {
        if (!RoxyBootstrapState.isVoxyLoaded() || voxyCommonInitialized) return;
        voxyCommonInitialized = true;
        invokeEntrypoint("me.cortex.voxy.commonImpl.VoxyCommon", "onInitialize");
    }

    static void invokeEntrypoint(String className, String methodName) {
        try {
            ClassLoader loader = RoxyFabricMain.class.getClassLoader();
            Class<?> type = Class.forName(className, true, loader);
            Object instance = type.getDeclaredConstructor().newInstance();
            Method method = type.getMethod(methodName);
            method.invoke(instance);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception instanceof InvocationTargetException inv && inv.getCause() != null
                    ? inv.getCause()
                    : exception;
            RoxyBootstrapState.markFailed(cause);
            LOGGER.error("Roxy failed invoking {}.{}", className, methodName, cause);
            throw new RuntimeException("Roxy failed invoking " + className + "." + methodName, cause);
        } catch (LinkageError error) {
            RoxyBootstrapState.markFailed(error);
            LOGGER.error("Roxy failed linking {}.{}", className, methodName, error);
            throw error;
        }
    }
}
