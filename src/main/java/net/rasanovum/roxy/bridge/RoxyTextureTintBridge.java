package net.rasanovum.roxy.bridge;

//? if fabric {
/*import net.minecraft.client.renderer.RenderType;
*///?}
import org.lwjgl.system.MemoryUtil;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;

public final class RoxyTextureTintBridge {
    private static final ClassValue<ConcurrentHashMap<Class<?>, Accessors>> ACCESSORS = new ClassValue<>() {
        @Override
        protected ConcurrentHashMap<Class<?>, Accessors> computeValue(Class<?> type) {
            return new ConcurrentHashMap<>();
        }
    };

    private RoxyTextureTintBridge() {
    }

    public static void putTextures(boolean darkened, Object[] textures, Object buffer, Object layer) {
        if (textures == null || buffer == null) {
            throw new IllegalStateException("Unsupported Voxy model atlas layout");
        }
        try {
            Accessors a = ACCESSORS.get(textures.getClass()).computeIfAbsent(
                    buffer.getClass(),
                    bufferType -> resolveAccessors(textures.getClass(), bufferType)
            );
            a.upload.invokeExact(darkened, (Object) textures, buffer);
            //? if fabric {
            /*if (layer == RenderType.translucent()) return;
            *///?} else {
            if (layer == a.translucent) return;
            //?}
            long address = a.address.getLong(buffer);
            if (address == 0L || textures.length != 6 || a.size.getLong(buffer) < 6L * 16 * 16 * 4) {
                throw new IllegalStateException("Unsupported Voxy model atlas layout");
            }
            for (int face = 0; face < textures.length; face++) {
                Object texture = textures[face];
                if (texture == null) {
                    throw new IllegalStateException("Unsupported Voxy model face data");
                }
                if ((int) a.width.invokeExact(texture) != 16 || (int) a.height.invokeExact(texture) != 16) {
                    throw new IllegalStateException("Unsupported Voxy model face size");
                }
                int[] colour = (int[]) a.colour.invokeExact(texture);
                int[] depth = (int[]) a.depth.invokeExact(texture);
                encodeFace(colour, depth, address + ((face >> 1) * 16L + (face & 1) * 16L * 48) * 4);
            }
        } catch (RuntimeException runtime) {
            throw runtime;
        } catch (Error error) {
            throw error;
        } catch (Throwable throwable) {
            throw new IllegalStateException("Unable to upload Voxy tint metadata", throwable);
        }
    }

    public static void encodeFace(int[] colour, int[] depth, long address) {
        if (address == 0L || colour == null || depth == null || colour.length != 256 || depth.length != 256) {
            throw new IllegalStateException("Unsupported Voxy face data");
        }
        boolean tinted = false;
        boolean untinted = false;
        for (int i = 0; i < 256; i++) {
            if ((colour[i] >>> 24) <= 25) continue;
            if ((depth[i] & 128) != 0) tinted = true;
            else untinted = true;
        }
        if (!tinted || !untinted) return;
        for (int i = 0; i < 256; i++) {
            if ((colour[i] >>> 24) <= 25) continue;
            long pixel = address + ((i & 15) + (i >> 4) * 48L) * 4;
            int alpha = (depth[i] & 128) != 0 ? 255 : 254;
            MemoryUtil.memPutInt(pixel, MemoryUtil.memGetInt(pixel) & 0xFFFFFF | alpha << 24);
        }
    }

    private static Accessors resolveAccessors(Class<?> texturesType, Class<?> bufferType) {
        try {
            Class<?> data = texturesType.getComponentType();
            ClassLoader loader = data.getClassLoader();
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            Method uploadMethod = Class.forName("me.cortex.voxy.client.core.model.MipGen", false, loader)
                    .getMethod("putTextures", boolean.class, texturesType, bufferType);
            Method colourMethod = data.getMethod("colour");
            Method depthMethod = data.getMethod("depth");
            Method widthMethod = data.getMethod("width");
            Method heightMethod = data.getMethod("height");
            Field address = bufferType.getField("address");
            Field size = bufferType.getField("size");
            uploadMethod.trySetAccessible();
            colourMethod.trySetAccessible();
            depthMethod.trySetAccessible();
            widthMethod.trySetAccessible();
            heightMethod.trySetAccessible();
            address.trySetAccessible();
            size.trySetAccessible();
            MethodHandle upload = lookup.unreflect(uploadMethod)
                    .asType(MethodType.methodType(void.class, boolean.class, Object.class, Object.class));
            MethodHandle colour = lookup.unreflect(colourMethod)
                    .asType(MethodType.methodType(int[].class, Object.class));
            MethodHandle depth = lookup.unreflect(depthMethod)
                    .asType(MethodType.methodType(int[].class, Object.class));
            MethodHandle width = lookup.unreflect(widthMethod)
                    .asType(MethodType.methodType(int.class, Object.class));
            MethodHandle height = lookup.unreflect(heightMethod)
                    .asType(MethodType.methodType(int.class, Object.class));
            //? if fabric {
            /*return new Accessors(upload, colour, depth, width, height, address, size);
            *///?} else {
            Object translucent = Class.forName("net.minecraft.client.renderer.RenderType", false, loader)
                    .getMethod("translucent").invoke(null);
            return new Accessors(upload, colour, depth, width, height, address, size, translucent);
            //?}
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to resolve Voxy tint metadata accessors", exception);
        }
    }

    private record Accessors(
            MethodHandle upload,
            MethodHandle colour,
            MethodHandle depth,
            MethodHandle width,
            MethodHandle height,
            Field address,
            //? if fabric {
            /*Field size
            *///?} else {
            Field size,
            Object translucent
            //?}
    ) {
    }
}
