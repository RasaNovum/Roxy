package net.rasanovum.roxy.bridge;

//? if >=1.21.11 {
/*import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.IdMapper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;

public final class RoxyColorBridge {
    private static final Field BACKING_FIELD = findBackingField();
    private static volatile CachedMapper cachedMapper;

    private RoxyColorBridge() {
    }

    public static BlockColor getBlockColor(BlockColors colors, Block block) {
        if (colors == null || block == null) {
            return null;
        }

        Object backing = readBacking(colors);
        if (backing == null) {
            throw new IllegalStateException("BlockColors backing store is null");
        }
        if (backing instanceof Map<?, ?> map) {
            Object color = map.get(block);
            return color instanceof BlockColor blockColor ? blockColor : null;
        }
        if (backing instanceof IdMapper<?> mapper) {
            int id = BuiltInRegistries.BLOCK.getId(block);
            if (id < 0) {
                return null;
            }
            Object color = mapper.byId(id);
            return color instanceof BlockColor blockColor ? blockColor : null;
        }
        throw new IllegalStateException("Unsupported BlockColors backing store: "
                + backing.getClass().getName());
    }

    @SuppressWarnings("unchecked")
    public static IdMapper<BlockColor> getColorMapper(BlockColors colors) {
        if (colors == null) {
            return null;
        }

        Object backing = readBacking(colors);
        if (backing == null) {
            throw new IllegalStateException("BlockColors backing store is null");
        }
        if (backing instanceof IdMapper<?> mapper) {
            return (IdMapper<BlockColor>) mapper;
        }
        if (!(backing instanceof Map<?, ?> map)) {
            throw new IllegalStateException("Unsupported BlockColors backing store: "
                    + backing.getClass().getName());
        }

        int size = map.size();
        CachedMapper existing = cachedMapper;
        if (existing != null && existing.colors.get() == colors && existing.size == size) {
            return existing.mapper;
        }

        IdMapper<BlockColor> result = new IdMapper<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof Block block)
                    || !(entry.getValue() instanceof BlockColor color)) {
                continue;
            }
            int id = BuiltInRegistries.BLOCK.getId(block);
            if (id >= 0) {
                result.addMapping(color, id);
            }
        }
        cachedMapper = new CachedMapper(new WeakReference<>(colors), size, result);
        return result;
    }

    private static Object readBacking(BlockColors colors) {
        try {
            return BACKING_FIELD.get(colors);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to read BlockColors backing store", exception);
        }
    }

    private static Field findBackingField() {
        Field fallback = null;
        for (Class<?> current = BlockColors.class; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Class<?> type = field.getType();
                if (!IdMapper.class.isAssignableFrom(type) && !Map.class.isAssignableFrom(type)) {
                    continue;
                }
                if (field.getName().equals("blockColors")) {
                    if (!field.trySetAccessible()) {
                        throw new IllegalStateException("Unable to access BlockColors field " + field.getName());
                    }
                    return field;
                }
                if (fallback == null && !field.getName().equals("coloringStates") && matchesBlockColorMap(field)) {
                    fallback = field;
                }
            }
        }
        if (fallback != null) {
            if (!fallback.trySetAccessible()) {
                throw new IllegalStateException("Unable to access BlockColors field " + fallback.getName());
            }
            return fallback;
        }
        throw new IllegalStateException("Unable to locate BlockColors backing store");
    }

    private static boolean matchesBlockColorMap(Field field) {
        if (IdMapper.class.isAssignableFrom(field.getType())) return true;
        Type generic = field.getGenericType();
        if (generic instanceof ParameterizedType parameterized) {
            Type[] args = parameterized.getActualTypeArguments();
            if (args.length == 2 && args[1] == BlockColor.class) return true;
            return false;
        }
        return true;
    }

    private record CachedMapper(WeakReference<BlockColors> colors, int size, IdMapper<BlockColor> mapper) {
    }
}
*///?} else {
import net.rasanovum.roxy.util.RoxyClassLoaders;

import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;

public final class RoxyColorBridge {
    private static final ClassValue<Field> BACKING_FIELDS = new ClassValue<>() {
        @Override
        protected Field computeValue(Class<?> type) {
            return findBackingField(type);
        }
    };
    private static final ClassValue<RegistryAccessors> REGISTRY_ACCESSORS = new ClassValue<>() {
        @Override
        protected RegistryAccessors computeValue(Class<?> colorsClass) {
            return resolveRegistryAccessors(colorsClass);
        }
    };
    private static volatile CachedMapper cachedMapper;

    private RoxyColorBridge() {
    }

    public static int mix(int first, int second, int weight) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = (first >>> shift) & 255;
            int b = (second >>> shift) & 255;
            result |= ((a * weight + b * (255 - weight) + 255) >>> 8) << shift;
        }
        return result;
    }

    public static Object getBlockColor(Object colors, Object block) {
        if (colors == null || block == null) {
            return null;
        }

        try {
            Object backing = readBacking(colors);
            if (backing == null) {
                throw new IllegalStateException("BlockColors backing store is null");
            }
            if (backing instanceof Map<?, ?> map) {
                return map.get(block);
            }
            if (backing.getClass().getName().equals("net.minecraft.core.IdMapper")) {
                RegistryAccessors accessors = REGISTRY_ACCESSORS.get(colors.getClass());
                int id = ((Number) accessors.getId.invoke(accessors.blockRegistry, block)).intValue();
                return id >= 0 ? accessors.byId.invoke(backing, id) : null;
            }
            throw new IllegalStateException("Unsupported BlockColors backing store: "
                    + backing.getClass().getName());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to resolve BlockColor provider", exception);
        }
    }

    public static Object getColorMapper(Object colors) {
        if (colors == null) {
            return null;
        }

        try {
            Object backing = readBacking(colors);
            if (backing == null) {
                throw new IllegalStateException("BlockColors backing store is null");
            }
            if (backing.getClass().getName().equals("net.minecraft.core.IdMapper")) {
                return backing;
            }
            if (!(backing instanceof Map<?, ?> map)) {
                throw new IllegalStateException("Unsupported BlockColors backing store: "
                        + backing.getClass().getName());
            }

            int size = map.size();
            CachedMapper existing = cachedMapper;
            if (existing != null && existing.colors.get() == colors && existing.size == size) {
                return existing.mapper;
            }

            RegistryAccessors accessors = REGISTRY_ACCESSORS.get(colors.getClass());
            Object result = accessors.idMapperConstructor.newInstance();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                int id = ((Number) accessors.getId.invoke(accessors.blockRegistry, entry.getKey())).intValue();
                if (id >= 0) {
                    accessors.addMapping.invoke(result, entry.getValue(), id);
                }
            }
            cachedMapper = new CachedMapper(new WeakReference<>(colors), size, result);
            return result;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to adapt BlockColors backing store", exception);
        }
    }

    public static int linearToSrgbChannel(float linear) {
        if (Float.isNaN(linear)) {
            return 0;
        }

        float clamped = Math.max(0.0F, Math.min(1.0F, linear));
        float srgb = clamped <= 0.0031308F
                ? clamped * 12.92F
                : 1.055F * (float) Math.pow(clamped, 1.0 / 2.4) - 0.055F;
        return Math.max(0, Math.min(255, Math.round(srgb * 255.0F)));
    }

    private static Object readBacking(Object colors) throws IllegalAccessException {
        return BACKING_FIELDS.get(colors.getClass()).get(colors);
    }

    private static Field findBackingField(Class<?> owner) {
        Field fallback = null;
        for (Class<?> current = owner; current != null; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Class<?> type = field.getType();
                if (!Map.class.isAssignableFrom(type)
                        && !type.getName().equals("net.minecraft.core.IdMapper")) {
                    continue;
                }
                if (field.getName().equals("blockColors")) {
                    if (!field.trySetAccessible()) {
                        throw new IllegalStateException("Unable to access BlockColors field " + field.getName());
                    }
                    return field;
                }
                if (fallback == null && !field.getName().equals("coloringStates")) {
                    fallback = field;
                }
            }
        }
        if (fallback != null) {
            if (!fallback.trySetAccessible()) {
                throw new IllegalStateException("Unable to access BlockColors field " + fallback.getName());
            }
            return fallback;
        }
        throw new IllegalStateException("Unable to locate BlockColors backing store");
    }

    private static RegistryAccessors resolveRegistryAccessors(Class<?> colorsClass) {
        try {
            ClassLoader minecraftLoader = RoxyClassLoaders.findGameLoader(colorsClass.getClassLoader());
            Class<?> idMapperClass = Class.forName("net.minecraft.core.IdMapper", false, minecraftLoader);
            Constructor<?> idMapperConstructor = idMapperClass.getConstructor();
            Method addMapping = idMapperClass.getMethod("addMapping", Object.class, int.class);
            Method byId = idMapperClass.getMethod("byId", int.class);
            Class<?> registries = Class.forName(
                    "net.minecraft.core.registries.BuiltInRegistries",
                    false,
                    minecraftLoader
            );
            Object blockRegistry = registries.getField("BLOCK").get(null);
            Method getId = findGetId(blockRegistry.getClass());
            return new RegistryAccessors(
                    idMapperConstructor,
                    addMapping,
                    byId,
                    blockRegistry,
                    getId
            );
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to resolve Minecraft block registry accessors", exception);
        }
    }

    private static Method findGetId(Class<?> registryClass) {
        for (Method method : registryClass.getMethods()) {
            if (method.getName().equals("getId")
                    && method.getParameterCount() == 1
                    && method.getReturnType() == int.class) {
                method.trySetAccessible();
                return method;
            }
        }
        throw new IllegalStateException("Unable to locate registry getId method");
    }

    private record CachedMapper(WeakReference<Object> colors, int size, Object mapper) {
    }

    private record RegistryAccessors(
            Constructor<?> idMapperConstructor,
            Method addMapping,
            Method byId,
            Object blockRegistry,
            Method getId
    ) {
    }
}
//?}
