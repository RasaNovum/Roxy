package net.rasanovum.roxyhost;

import java.nio.FloatBuffer;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.LongConsumer;
import java.util.function.Supplier;
import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class RoxyLegacyUniformBridge {
    private static final RoxyCameraPositionState CAMERA_POSITION = new RoxyCameraPositionState();

    private RoxyLegacyUniformBridge() {
    }

    public static void beginCameraUniformUpdate() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.gameRenderer == null || minecraft.getCameraEntity() == null) {
            return;
        }
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        CAMERA_POSITION.update(minecraft.level, minecraft.getCameraEntity(), camera.x, camera.y, camera.z);
    }

    public static void registerCameraPositionUniforms(Object holder) {
        CAMERA_POSITION.reset();
        ClassLoader loader = holder.getClass().getClassLoader();
        try {
            Class<?> notifierType = Class.forName("net.coderbot.iris.gl.state.ValueUpdateNotifier", false, loader);
            Method uniform3f = holder.getClass().getDeclaredMethod("uniform3f", String.class, Supplier.class, notifierType);
            uniform3f.setAccessible(true);
            uniform3f.invoke(holder, "cameraPositionFract", (Supplier<Vector3f>) CAMERA_POSITION::currentFract, null);
            uniform3f.invoke(holder, "previousCameraPositionFract", (Supplier<Vector3f>) CAMERA_POSITION::previousFract, null);

            Class<?> uniformType = Class.forName("net.coderbot.iris.gl.uniform.UniformType", false, loader);
            Object int4Token = uniformType.getField("VEC4I").get(null);
            Class<?> writerType = Class.forName("it.unimi.dsi.fastutil.longs.Long2ObjectFunction", false, loader);
            Long2ObjectFunction<LongConsumer> writer = CAMERA_POSITION::int3Writer;
            Method inject = holder.getClass().getDeclaredMethod("injectDynamicUniformType", String.class, uniformType, writerType);
            inject.setAccessible(true);
            inject.invoke(holder, "cameraPositionInt", int4Token, writer);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new IllegalStateException("Roxy could not register Voxy camera uniforms", cause);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not register Voxy camera uniforms", exception);
        }
    }

    public static String adjustCameraUniformGlslType(String generatedType, String name, Object type) {
        return isCameraPositionInt(name, type) ? "ivec3" : generatedType;
    }

    public static int adjustCameraUniformOrdering(int generatedOrder, String name, Object type) {
        return isCameraPositionInt(name, type) ? 2 : generatedOrder;
    }

    public static int adjustCameraUniformWordCount(int generatedCount, String name, Object type) {
        return isCameraPositionInt(name, type) ? 3 : generatedCount;
    }

    private static boolean isCameraPositionInt(String name, Object type) {
        return name.equals("cameraPositionInt") && type instanceof Enum<?> value && value.name().equals("VEC4I");
    }

    public static Supplier<?> matrixSupplier(Supplier<?> source) {
        return () -> {
            Object value = source.get();
            if (value == null || value instanceof com.mojang.math.Matrix4f) return value;
            if (!(value instanceof Matrix4fc matrix)) {
                throw new IllegalArgumentException("Unsupported Oculus matrix supplier value: " + value.getClass().getName());
            }
            float[] values = new float[16];
            matrix.get(values);
            com.mojang.math.Matrix4f result = new com.mojang.math.Matrix4f();
            result.load(FloatBuffer.wrap(values));
            return result;
        };
    }

    public static void registerRelativeEyePosition(Object holder) {
        ClassLoader loader = holder.getClass().getClassLoader();
        try {
            Class<?> holderType = Class.forName("net.coderbot.iris.gl.uniform.DynamicUniformHolder", false, loader);
            Class<?> notifier = Class.forName("net.coderbot.iris.gl.state.ValueUpdateNotifier", false, loader);
            Class<?> stateType = Class.forName("net.coderbot.iris.uniforms.CapturedRenderingState", false, loader);
            Object state = stateType.getField("INSTANCE").get(null);
            var tickDelta = stateType.getMethod("getTickDelta");
            Supplier<Vector3f> value = () -> {
                try {
                    Minecraft minecraft = Minecraft.getInstance();
                    var entity = minecraft.getCameraEntity();
                    if (entity == null || minecraft.gameRenderer == null) {
                        return new Vector3f();
                    }
                    Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
                    Vec3 eye = entity.getEyePosition(((Number) tickDelta.invoke(state)).floatValue());
                    return new Vector3f((float) (camera.x - eye.x), (float) (camera.y - eye.y), (float) (camera.z - eye.z));
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException("Roxy could not read the Oculus frame tick delta", exception);
                }
            };
            holderType.getMethod("uniform3f", String.class, Supplier.class, notifier)
                    .invoke(holder, "relativeEyePosition", value, null);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new IllegalStateException("Roxy could not register Oculus eye position", cause);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not register Oculus eye position", exception);
        }
    }
}
