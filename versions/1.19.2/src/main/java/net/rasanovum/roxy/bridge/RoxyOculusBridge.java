package net.rasanovum.roxy.bridge;

import com.google.common.collect.ImmutableSet;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import org.lwjgl.system.MemoryUtil;

public final class RoxyOculusBridge {
    private RoxyOculusBridge() {
    }

    public static ImmutableSet<?> flippedAfterPrepare(Object pipeline) {
        try {
            Field field = pipeline.getClass().getDeclaredField("flippedAfterPrepare");
            field.setAccessible(true);
            return (ImmutableSet<?>) field.get(pipeline);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not access Oculus render target flips", exception);
        }
    }

    public static void addGbufferOrShadowSamplers(Object pipeline, Object samplers, Object images,
                                                  Supplier<?> flipped, boolean shadow,
                                                  boolean texture, boolean lightmap, boolean overlay) {
        ClassLoader loader = pipeline.getClass().getClassLoader();
        try {
            Class<?> availabilityType = Class.forName("net.coderbot.iris.gbuffer_overrides.matching.InputAvailability", false, loader);
            Object availability = availabilityType.getConstructor(boolean.class, boolean.class, boolean.class)
                    .newInstance(texture, lightmap, overlay);
            Class<?> samplerType = Class.forName("net.coderbot.iris.gl.sampler.SamplerHolder", false, loader);
            Class<?> imageType = Class.forName("net.coderbot.iris.gl.image.ImageHolder", false, loader);
            Method method = pipeline.getClass().getMethod("addGbufferOrShadowSamplers",
                    samplerType, imageType, Supplier.class, boolean.class, availabilityType);
            method.invoke(pipeline, samplers, images, flipped, shadow, availability);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) throw runtimeException;
            if (cause instanceof Error error) throw error;
            throw new IllegalStateException("Roxy could not initialize Oculus shader samplers", cause);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not initialize Oculus shader samplers", exception);
        }
    }
    private static final ClassValue<Field[]> VECTOR_FIELDS = new ClassValue<>() {
        @Override
        protected Field[] computeValue(Class<?> type) {
            String[] names = {"x", "y", "z", "w"};
            Field[] fields = new Field[names.length];
            for (int i = 0; i < names.length; i++) {
                try {
                    fields[i] = type.getField(names[i]);
                } catch (NoSuchFieldException ignored) {
                    break;
                }
            }
            return fields;
        }
    };

    private static final ClassValue<Method> MATRIX_GETTER = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            try {
                return type.getMethod("get", java.nio.FloatBuffer.class);
            } catch (NoSuchMethodException exception) {
                throw new IllegalStateException("Roxy could not access an Oculus matrix", exception);
            }
        }
    };

    public static void writeFloat2(Object value, long address) { writeFloatVector(value, address, 2); }
    public static void writeFloat3(Object value, long address) { writeFloatVector(value, address, 3); }
    public static void writeFloat4(Object value, long address) { writeFloatVector(value, address, 4); }
    public static void writeInt2(Object value, long address) { writeIntVector(value, address, 2); }

    public static void writeFloatVector(Object value, long address, int dimensions) {
        Field[] fields = VECTOR_FIELDS.get(value.getClass());
        try {
            for (int i = 0; i < dimensions; i++) MemoryUtil.memPutFloat(address + i * Float.BYTES, fields[i].getFloat(value));
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Roxy could not write an Oculus vector", exception);
        }
    }

    public static void writeIntVector(Object value, long address, int dimensions) {
        Field[] fields = VECTOR_FIELDS.get(value.getClass());
        try {
            for (int i = 0; i < dimensions; i++) MemoryUtil.memPutInt(address + i * Integer.BYTES, fields[i].getInt(value));
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Roxy could not write an Oculus vector", exception);
        }
    }

    public static void writeMatrix(Object value, long address) {
        try {
            MATRIX_GETTER.get(value.getClass()).invoke(value, MemoryUtil.memFloatBuffer(address, 16));
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) throw runtimeException;
            if (cause instanceof Error error) throw error;
            throw new IllegalStateException("Roxy could not write an Oculus matrix", cause);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not write an Oculus matrix", exception);
        }
    }

}
