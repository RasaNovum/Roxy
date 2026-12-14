package net.rasanovum.roxy.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Camera;
import net.rasanovum.roxy.fog.RoxyFogParameters;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RoxyIrisViewportCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String IRIS_UTIL = "me.cortex.voxy.client.core.util.IrisUtil";
    private static final String CAPTURED_VIEWPORT =
            "me.cortex.voxy.client.core.util.IrisUtil$CapturedViewportParameters";
    private static final String CHUNK_RENDER_MATRICES =
            "me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices";
    private static final String VOXY_RENDER_SYSTEM = "me.cortex.voxy.client.core.VoxyRenderSystem";

    private static volatile Accessors accessors;
    private static volatile boolean capturedViewportReady;
    private static volatile boolean captureSuccessLogged;
    private static volatile boolean accessorsFailureLogged;
    private static volatile boolean captureFailureLogged;

    private RoxyIrisViewportCompat() {
    }

    public static void capture(
            Object levelRenderer,
            Camera camera,
            Matrix4f positionMatrix,
            Matrix4f projectionMatrix
    ) {
        capturedViewportReady = false;
        Accessors current = getAccessors();
        if (current == null) {
            logAccessorsFailure();
            return;
        }

        Object captured = null;
        int[] savedViewport = null;
        try {
            if (!Boolean.TRUE.equals(current.shaderPackEnabled.invoke(null))) return;
            if (current.shadowActive != null && Boolean.TRUE.equals(current.shadowActive.invoke(null))) return;

            Class<?> matrixType = current.matricesConstructor.getParameterTypes()[0];
            Object matrices = current.matricesConstructor.newInstance(
                    convertMatrix(matrixType, projectionMatrix), convertMatrix(matrixType, positionMatrix));
            Object position = camera.getClass().getMethod("getPosition").invoke(camera);
            captured = current.capturedConstructor.newInstance(
                    matrices,
                    RoxyFogParameters.current(),
                    coordinate(position, "x"),
                    coordinate(position, "y"),
                    coordinate(position, "z")
            );
            current.capturedViewport.set(null, captured);

            Method getRenderSystem = levelRenderer.getClass().getMethod("voxy$getRenderSystem");
            Object renderer = getRenderSystem.invoke(levelRenderer);
            if (renderer != null) {
                int[] dimensions = getMainTargetDimensions(levelRenderer.getClass().getClassLoader());
                if (dimensions[0] <= 0 || dimensions[1] <= 0) return;
                savedViewport = new int[4];
                GL11.glGetIntegerv(GL11.GL_VIEWPORT, savedViewport);
                GL11.glViewport(0, 0, dimensions[0], dimensions[1]);
                Object viewport = current.apply.invoke(captured, renderer);
                if (viewport != null) capturedViewportReady = true;
                if (!captureSuccessLogged) {
                    captureSuccessLogged = true;
                    LOGGER.info("Roxy Iris viewport bridge active at {}x{}", dimensions[0], dimensions[1]);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            if (!captureFailureLogged) {
                captureFailureLogged = true;
                LOGGER.warn("Roxy could not apply Voxy's Iris viewport bridge", exception);
            }
        } finally {
            if (savedViewport != null) {
                GL11.glViewport(savedViewport[0], savedViewport[1], savedViewport[2], savedViewport[3]);
            }
            if (captured != null) {
                try {
                    current.capturedViewport.set(null, null);
                } catch (IllegalAccessException exception) {
                    if (!captureFailureLogged) {
                        captureFailureLogged = true;
                        LOGGER.warn("Roxy could not clear Voxy's captured Iris viewport", exception);
                    }
                }
            }
        }
    }

    private static int[] getMainTargetDimensions(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft", false, loader);
        Object minecraft = minecraftClass.getMethod("getInstance").invoke(null);
        Object target = minecraftClass.getMethod("getMainRenderTarget").invoke(minecraft);
        return new int[]{target.getClass().getField("width").getInt(target), target.getClass().getField("height").getInt(target)};
    }

    public static boolean consumeCapturedViewport() {
        if (!capturedViewportReady) return false;
        capturedViewportReady = false;
        return true;
    }

    private static Accessors getAccessors() {
        Accessors current = accessors;
        if (current != null) return current;

        try {
            ClassLoader loader = findMinecraftLoader();
            Class<?> irisUtil = Class.forName(IRIS_UTIL, false, loader);
            Class<?> matrices = Class.forName(CHUNK_RENDER_MATRICES, false, loader);
            Class<?> captured = Class.forName(CAPTURED_VIEWPORT, false, loader);
            Class<?> renderSystem = Class.forName(VOXY_RENDER_SYSTEM, false, loader);

            Constructor<?> matricesConstructor = findMatricesConstructor(matrices);
            Constructor<?> capturedConstructor = findCapturedConstructor(captured, matrices);
            Method shadowActive = null;
            try {
                shadowActive = irisUtil.getMethod("irisShadowActive");
            } catch (NoSuchMethodException ignored) {
            }
            current = new Accessors(
                    irisUtil.getMethod("irisShaderPackEnabled"),
                    shadowActive,
                    irisUtil.getField("CAPTURED_VIEWPORT_PARAMETERS"),
                    matricesConstructor,
                    capturedConstructor,
                    captured.getMethod("apply", renderSystem)
            );
            accessors = current;
            return current;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            if (!accessorsFailureLogged) {
                accessorsFailureLogged = true;
                LOGGER.warn("Roxy could not resolve Voxy's Iris viewport bridge", exception);
            }
            return null;
        }
    }

    private static double coordinate(Object position, String name) throws ReflectiveOperationException {
        return ((Number) position.getClass().getField(name).get(position)).doubleValue();
    }

    private static void logAccessorsFailure() {
        if (!accessorsFailureLogged) {
            accessorsFailureLogged = true;
            LOGGER.warn("Roxy could not resolve Voxy's Iris viewport bridge");
        }
    }

    private static Constructor<?> findMatricesConstructor(Class<?> matrices) {
        for (Constructor<?> constructor : matrices.getConstructors()) {
            Class<?>[] parameters = constructor.getParameterTypes();
            if (parameters.length == 2
                    && parameters[0].getName().equals("repack.joml.Matrix4f")
                    && parameters[1].equals(parameters[0])) {
                return constructor;
            }
        }
        throw new IllegalStateException("Sodium ChunkRenderMatrices constructor was not found");
    }

    private static Object convertMatrix(Class<?> type, Matrix4f matrix) throws ReflectiveOperationException {
        float[] values = new float[16];
        matrix.get(values);
        Object result = type.getConstructor().newInstance();
        type.getMethod("set", float[].class).invoke(result, (Object) values);
        return result;
    }

    private static Constructor<?> findCapturedConstructor(Class<?> captured, Class<?> matrices) {
        for (Constructor<?> constructor : captured.getConstructors()) {
            Class<?>[] parameters = constructor.getParameterTypes();
            if (parameters.length == 5
                    && parameters[0].isAssignableFrom(matrices)
                    && parameters[1].isAssignableFrom(RoxyFogParameters.class)
                    && parameters[2] == double.class
                    && parameters[3] == double.class
                    && parameters[4] == double.class) {
                return constructor;
            }
        }
        throw new IllegalStateException("Voxy CapturedViewportParameters constructor was not found");
    }

    private static ClassLoader findMinecraftLoader() {
        ClassLoader[] candidates = {
                Thread.currentThread().getContextClassLoader(),
                RoxyIrisViewportCompat.class.getClassLoader(),
                ClassLoader.getSystemClassLoader()
        };
        for (ClassLoader candidate : candidates) {
            if (candidate == null) continue;
            try {
                Class.forName("net.minecraft.client.Minecraft", false, candidate);
                return candidate;
            } catch (ClassNotFoundException ignored) {
            }
        }
        throw new IllegalStateException("Unable to locate Minecraft's client class loader");
    }

    private record Accessors(
            Method shaderPackEnabled,
            Method shadowActive,
            Field capturedViewport,
            Constructor<?> matricesConstructor,
            Constructor<?> capturedConstructor,
            Method apply
    ) {
    }
}

