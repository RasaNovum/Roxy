package net.rasanovum.roxy.bridge;

public final class RoxyMatrixBridge {
    private RoxyMatrixBridge() {
    }

    public static Object convert(Object source) {
        try {
            float[] elements = new float[16];
            source.getClass().getMethod("get", float[].class).invoke(source, (Object) elements);
            Class<?> matrix = Class.forName("org.joml.Matrix4f", true, source.getClass().getClassLoader());
            Object result = matrix.getConstructor().newInstance();
            matrix.getMethod("set", float[].class).invoke(result, (Object) elements);
            return result;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not convert Embeddium's matrix", exception);
        }
    }

    public static Object toMinecraft(Object source) {
        try {
            float[] elements = new float[16];
            source.getClass().getMethod("get", float[].class).invoke(source, (Object) elements);
            Class<?> matrix = Class.forName("com.mojang.math.Matrix4f", false,
                    Thread.currentThread().getContextClassLoader());
            return matrix.getConstructor(float[].class).newInstance((Object) elements);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not convert the Minecraft matrix", exception);
        }
    }
}
