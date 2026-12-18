package net.rasanovum.roxy.compat;

import net.rasanovum.roxy.fog.RoxyFogParameters;
import net.rasanovum.roxy.util.RoxyClassLoaders;
import net.rasanovum.roxy.util.RoxyReflection;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RoxyIrisViewportCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String IRIS_UTIL = "me.cortex.voxy.client.core.util.IrisUtil";
    private static final String CAPTURED_VIEWPORT =
            "me.cortex.voxy.client.core.util.IrisUtil$CapturedViewportParameters";
    private static final String CHUNK_RENDER_MATRICES =
            "net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices";
    private static final String LEGACY_CHUNK_RENDER_MATRICES =
            "me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices";
    private static final String VOXY_RENDER_SYSTEM = "me.cortex.voxy.client.core.VoxyRenderSystem";
    private static final String VOXY_RENDER_BRIDGE = "me.cortex.voxy.client.core.IGetVoxyRenderSystem";
    //? if <=1.19.2 {
    /*private static final String REPACK_MATRIX4F = "net.rasanovum.roxy.repack.joml.Matrix4f";
    private static final float[] MATRIX_BUFFER = new float[16];
    *///?}
    private static final int[] SAVED_VIEWPORT = new int[4];

    private static volatile Accessors accessors;
    private static volatile boolean lookupAttempted;
    private static volatile boolean capturedViewportReady;
    private static volatile boolean captureSuccessLogged;
    private static volatile boolean accessorsFailureLogged;
    private static volatile boolean captureFailureLogged;

    private RoxyIrisViewportCompat() {
    }

    //? if forge {
    /*public static void capture(Object levelRenderer, net.minecraft.client.Camera camera, Matrix4f positionMatrix, Matrix4f projectionMatrix) {
        if (camera == null) return;
        net.minecraft.world.phys.Vec3 pos = camera.getPosition();
        capture(levelRenderer, pos.x, pos.y, pos.z, positionMatrix, projectionMatrix);
    }
    *///?}

    public static void capture(
            Object levelRenderer,
            double cameraX,
            double cameraY,
            double cameraZ,
            Matrix4f positionMatrix,
            Matrix4f projectionMatrix
    ) {
        if (levelRenderer == null) return;
        if (!RoxyVoxyRendererReloadCompat.shouldCreateVoxyRenderer(levelRenderer)) return;

        Accessors current = getAccessors(levelRenderer.getClass().getClassLoader());
        if (current == null) return;

        Object captured = null;
        boolean viewportOverridden = false;
        try {
            if (!Boolean.TRUE.equals(current.shaderPackEnabled.invoke(null))) return;
            if (current.shadowActive != null && Boolean.TRUE.equals(current.shadowActive.invoke(null))) return;
            capturedViewportReady = false;

            //? if <=1.19.2 {
            /*Object matrices = current.matricesConstructor.newInstance(
                    copyMatrix(current, projectionMatrix),
                    copyMatrix(current, positionMatrix)
            );
            *///?} else {
            Object matrices = current.matricesConstructor.newInstance(projectionMatrix, positionMatrix);
            //?}
            captured = current.capturedConstructor.newInstance(
                    matrices,
                    RoxyFogParameters.current(),
                    cameraX,
                    cameraY,
                    cameraZ
            );
            current.capturedViewport.set(null, captured);

            Object renderer = current.getRenderSystem.invoke(levelRenderer);
            if (renderer != null) {
                Object minecraft = current.minecraftInstance.invoke(null);
                Object target = minecraft == null ? null : current.getMainRenderTarget.invoke(minecraft);
                if (target != null) {
                    int width = current.targetWidth.getInt(target);
                    int height = current.targetHeight.getInt(target);
                    if (width <= 0 || height <= 0) return;
                    GL11.glGetIntegerv(GL11.GL_VIEWPORT, SAVED_VIEWPORT);
                    viewportOverridden = true;
                    GL11.glViewport(0, 0, width, height);
                    Object viewport = current.apply.invoke(captured, renderer);
                    if (viewport != null) capturedViewportReady = true;
                    if (!captureSuccessLogged) {
                        captureSuccessLogged = true;
                        LOGGER.info("Roxy Iris viewport bridge active at {}x{}", width, height);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            if (!captureFailureLogged) {
                captureFailureLogged = true;
                LOGGER.warn("Roxy could not apply Voxy's Iris viewport bridge", exception);
            }
        } finally {
            if (viewportOverridden) {
                GL11.glViewport(SAVED_VIEWPORT[0], SAVED_VIEWPORT[1], SAVED_VIEWPORT[2], SAVED_VIEWPORT[3]);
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

    public static boolean consumeCapturedViewport() {
        if (!capturedViewportReady) return false;
        capturedViewportReady = false;
        return true;
    }

    private static Accessors getAccessors(ClassLoader hint) {
        Accessors current = accessors;
        if (current != null || lookupAttempted) return current;

        synchronized (RoxyIrisViewportCompat.class) {
            current = accessors;
            if (current != null || lookupAttempted) return current;
            lookupAttempted = true;
            try {
                ClassLoader loader = RoxyClassLoaders.findGameLoader(hint);
                Class<?> irisUtil = Class.forName(IRIS_UTIL, false, loader);
                Class<?> matrices = loadChunkRenderMatrices(loader);
                Class<?> captured = Class.forName(CAPTURED_VIEWPORT, false, loader);
                Class<?> renderSystem = Class.forName(VOXY_RENDER_SYSTEM, false, loader);
                Class<?> renderBridge = Class.forName(VOXY_RENDER_BRIDGE, false, loader);
                Class<?> minecraftClass = RoxyClassLoaders.loadMinecraftClass("net.minecraft.client.Minecraft", loader);
                Class<?> renderTargetClass = RoxyClassLoaders.loadMinecraftClass("com.mojang.blaze3d.pipeline.RenderTarget", loader);

                Method shadowActive = RoxyReflection.tryFindMethod(irisUtil, "irisShadowActive");
                //? if <=1.19.2 {
                /*Class<?> repackMatrix = Class.forName(REPACK_MATRIX4F, false, loader);
                Constructor<?> matricesConstructor = findMatricesConstructor(matrices, repackMatrix);
                Constructor<?> capturedConstructor = findCapturedConstructor(captured, matrices);
                current = new Accessors(
                        irisUtil.getMethod("irisShaderPackEnabled"),
                        shadowActive,
                        irisUtil.getField("CAPTURED_VIEWPORT_PARAMETERS"),
                        matricesConstructor,
                        capturedConstructor,
                        captured.getMethod("apply", renderSystem),
                        renderBridge.getMethod("voxy$getRenderSystem"),
                        RoxyReflection.findMethod(minecraftClass, "getInstance"),
                        RoxyReflection.findMethod(minecraftClass, "getMainRenderTarget"),
                        RoxyReflection.findField(renderTargetClass, "width"),
                        RoxyReflection.findField(renderTargetClass, "height"),
                        repackMatrix.getConstructor(),
                        repackMatrix.getMethod("set", float[].class)
                );
                *///?} else {
                Constructor<?> matricesConstructor = findMatricesConstructor(matrices, Matrix4f.class);
                Constructor<?> capturedConstructor = findCapturedConstructor(captured, matrices);
                current = new Accessors(
                        irisUtil.getMethod("irisShaderPackEnabled"),
                        shadowActive,
                        irisUtil.getField("CAPTURED_VIEWPORT_PARAMETERS"),
                        matricesConstructor,
                        capturedConstructor,
                        captured.getMethod("apply", renderSystem),
                        renderBridge.getMethod("voxy$getRenderSystem"),
                        RoxyReflection.findMethod(minecraftClass, "getInstance"),
                        RoxyReflection.findMethod(minecraftClass, "getMainRenderTarget"),
                        RoxyReflection.findField(renderTargetClass, "width"),
                        RoxyReflection.findField(renderTargetClass, "height")
                );
                //?}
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
    }

    private static Class<?> loadChunkRenderMatrices(ClassLoader loader) throws ClassNotFoundException {
        try {
            return Class.forName(CHUNK_RENDER_MATRICES, false, loader);
        } catch (ClassNotFoundException ignored) {
            return Class.forName(LEGACY_CHUNK_RENDER_MATRICES, false, loader);
        }
    }

    private static Constructor<?> findMatricesConstructor(Class<?> matrices, Class<?> matrixType) {
        for (Constructor<?> constructor : matrices.getConstructors()) {
            Class<?>[] parameters = constructor.getParameterTypes();
            if (parameters.length == 2
                    && parameters[0].isAssignableFrom(matrixType)
                    && parameters[1].isAssignableFrom(matrixType)) {
                return constructor;
            }
        }
        throw new IllegalStateException("Sodium ChunkRenderMatrices constructor was not found");
    }

    //? if <=1.19.2 {
    /*private static Object copyMatrix(Accessors current, Matrix4f source) throws ReflectiveOperationException {
        source.get(MATRIX_BUFFER);
        Object copy = current.repackMatrixConstructor.newInstance();
        current.repackMatrixSet.invoke(copy, (Object) MATRIX_BUFFER);
        return copy;
    }
    *///?}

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

    private record Accessors(
            Method shaderPackEnabled,
            Method shadowActive,
            Field capturedViewport,
            Constructor<?> matricesConstructor,
            Constructor<?> capturedConstructor,
            Method apply,
            Method getRenderSystem,
            Method minecraftInstance,
            Method getMainRenderTarget,
            Field targetWidth,
            Field targetHeight
            //? if <=1.19.2 {
            /*, Constructor<?> repackMatrixConstructor,
            Method repackMatrixSet
            *///?}
    ) {
    }
}
