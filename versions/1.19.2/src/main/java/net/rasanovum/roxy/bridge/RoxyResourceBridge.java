package net.rasanovum.roxy.bridge;

public final class RoxyResourceBridge {
    private RoxyResourceBridge() {
    }

    public static Object parse(String location) {
        try {
            Class<?> type = Class.forName("net.minecraft.resources.ResourceLocation", false,
                    Thread.currentThread().getContextClassLoader());
            return type.getConstructor(String.class).newInstance(location);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not parse a resource location", exception);
        }
    }

    public static Object create(String namespace, String path) {
        try {
            Class<?> type = Class.forName("net.minecraft.resources.ResourceLocation", false,
                    Thread.currentThread().getContextClassLoader());
            return type.getConstructor(String.class, String.class).newInstance(namespace, path);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not create a resource location", exception);
        }
    }
}
