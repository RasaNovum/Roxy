package net.rasanovum.roxy.bridge;

//? if fabric {
/*import net.minecraft.client.renderer.texture.TextureAtlas;

public final class RoxyTextureAtlasBridge {
    private RoxyTextureAtlasBridge() {
    }

    public static int getMaxSupportedTextureSize(Object textureAtlas) {
        if (!(textureAtlas instanceof TextureAtlas atlas)) {
            throw new IllegalArgumentException("TextureAtlas is invalid: " + textureAtlas);
        }
        return atlas.maxSupportedTextureSize();
    }
}
*///?} else if <=1.19.2 {
/*import java.lang.reflect.Field;
import net.rasanovum.roxy.loader.RoxyMappings;

public final class RoxyTextureAtlasBridge {
    private static final ClassValue<Field> MAX_TEXTURE_SIZE = new ClassValue<>() {
        @Override
        protected Field computeValue(Class<?> type) {
            try {
                Field field = RoxyMappings.runtimeGetDeclaredField(type, "maxSupportedTextureSize");
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to access TextureAtlas.maxSupportedTextureSize", exception);
            }
        }
    };

    private RoxyTextureAtlasBridge() {
    }

    public static int getMaxSupportedTextureSize(Object textureAtlas) {
        if (textureAtlas == null) {
            throw new IllegalArgumentException("TextureAtlas is null");
        }
        try {
            return MAX_TEXTURE_SIZE.get(textureAtlas.getClass()).getInt(textureAtlas);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Unable to read TextureAtlas.maxSupportedTextureSize", exception);
        }
    }
}
*///?} else {
import java.lang.reflect.Method;

public final class RoxyTextureAtlasBridge {
    private static final ClassValue<Method> ACCESSOR = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> textureAtlasClass) {
            for (Method method : textureAtlasClass.getMethods()) {
                //? if forge {
                /*if (net.rasanovum.roxy.loader.RoxyMappings.runtimeMethodMatches(method, "maxSupportedTextureSize")
                        && method.getParameterCount() == 0
                        && method.getReturnType() == int.class) {
                *///?} else {
                if (method.getName().equals("maxSupportedTextureSize")
                        && method.getParameterCount() == 0
                        && method.getReturnType() == int.class) {
                //?}
                    return method;
                }
            }
            throw new IllegalStateException("No maxSupportedTextureSize accessor on " + textureAtlasClass.getName());
        }
    };

    private RoxyTextureAtlasBridge() {
    }

    public static int getMaxSupportedTextureSize(Object textureAtlas) {
        if (textureAtlas == null) {
            throw new IllegalArgumentException("TextureAtlas is null");
        }
        try {
            return (Integer) ACCESSOR.get(textureAtlas.getClass()).invoke(textureAtlas);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to bridge TextureAtlas.maxSupportedTextureSize", exception);
        }
    }
}
//?}
