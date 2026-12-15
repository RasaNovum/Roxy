package net.rasanovum.roxy.bridge;

import java.lang.reflect.Field;
import net.rasanovum.roxy.loader.RoxyMappings;

public final class RoxyTextureAtlasBridge {
    private static final ClassValue<Field> MAX_TEXTURE_SIZE = new ClassValue<>() {
        @Override protected Field computeValue(Class<?> type) {
            try {
                Field field = RoxyMappings.runtimeGetDeclaredField(type, "maxSupportedTextureSize");
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to access TextureAtlas.maxSupportedTextureSize", exception);
            }
        }
    };

    private RoxyTextureAtlasBridge() {}

    public static int getMaxSupportedTextureSize(Object textureAtlas) {
        try {
            return MAX_TEXTURE_SIZE.get(textureAtlas.getClass()).getInt(textureAtlas);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Unable to read TextureAtlas.maxSupportedTextureSize", exception);
        }
    }
}
