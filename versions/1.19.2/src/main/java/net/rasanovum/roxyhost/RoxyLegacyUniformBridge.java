package net.rasanovum.roxyhost;

import java.nio.FloatBuffer;
import java.lang.reflect.InvocationTargetException;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class RoxyLegacyUniformBridge {
    private RoxyLegacyUniformBridge() {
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
                    Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
                    Vec3 eye = java.util.Objects.requireNonNull(minecraft.getCameraEntity())
                            .getEyePosition(((Number) tickDelta.invoke(state)).floatValue());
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
