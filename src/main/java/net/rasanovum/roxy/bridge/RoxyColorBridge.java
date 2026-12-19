package net.rasanovum.roxy.bridge;

import net.rasanovum.roxy.util.RoxyClassLoaders;

import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.Optional;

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
                Object direct = map.get(block);
                if (direct != null) {
                    return direct;
                }
                RegistryAccessors accessors = REGISTRY_ACCESSORS.get(colors.getClass());
                if (accessors.forgeBlockRegistry != null && accessors.getDelegate != null) {
                    Object optional = accessors.getDelegate.invoke(accessors.forgeBlockRegistry, block);
                    if (optional instanceof Optional<?> delegate && delegate.isPresent()) {
                        return map.get(delegate.get());
                    }
                }
                return null;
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
                Object key = entry.getKey();
                if (key == null) {
                    continue;
                }
                if (accessors.holderClass != null && accessors.holderClass.isInstance(key)) {
                    key = accessors.holderValue.invoke(key);
                    if (key == null) {
                        continue;
                    }
                }
                int id = ((Number) accessors.getId.invoke(accessors.blockRegistry, key)).intValue();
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
        for (Class<?> current = owner; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField("blockColors");
                if (!Modifier.isStatic(field.getModifiers())
                        && (Map.class.isAssignableFrom(field.getType())
                        || field.getType().getName().equals("net.minecraft.core.IdMapper"))) {
                    if (!field.trySetAccessible()) {
                        throw new IllegalStateException("Unable to access BlockColors field " + field.getName());
                    }
                    return field;
                }
            } catch (NoSuchFieldException ignored) {
            }
        }
        Field fallback = null;
        for (Class<?> current = owner; current != null; current = current.getSuperclass()) {
            Field coloringStates = tryDeclaredField(current, "coloringStates");
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Class<?> type = field.getType();
                if (!Map.class.isAssignableFrom(type)
                        && !type.getName().equals("net.minecraft.core.IdMapper")) {
                    continue;
                }
                if (field.equals(coloringStates) || field.getName().equals("coloringStates")) {
                    continue;
                }
                if (fallback == null) {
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

    private static Field tryDeclaredField(Class<?> owner, String name) {
        try {
            return owner.getDeclaredField(name);
        } catch (NoSuchFieldException ignored) {
            return null;
        }
    }

    private static RegistryAccessors resolveRegistryAccessors(Class<?> colorsClass) {
        try {
            ClassLoader minecraftLoader = RoxyClassLoaders.findGameLoader(colorsClass.getClassLoader());
            Class<?> idMapperClass = Class.forName("net.minecraft.core.IdMapper", false, minecraftLoader);
            Constructor<?> idMapperConstructor = idMapperClass.getConstructor();
            Method addMapping = idMapperClass.getMethod("addMapping", Object.class, int.class);
            addMapping.trySetAccessible();
            Method byId = idMapperClass.getMethod("byId", int.class);
            byId.trySetAccessible();
            Object blockRegistry = resolveBlockRegistry(minecraftLoader);
            Method getId = resolveGetId(blockRegistry, minecraftLoader);
            Class<?> holderClass = null;
            Method holderValue = null;
            try {
                Class<?> resolvedHolder = Class.forName("net.minecraft.core.Holder", false, minecraftLoader);
                Method resolvedValue = resolvedHolder.getMethod("value");
                resolvedValue.trySetAccessible();
                holderClass = resolvedHolder;
                holderValue = resolvedValue;
            } catch (ReflectiveOperationException ignored) {
            }
            Object forgeBlockRegistry = null;
            Method getDelegate = null;
            try {
                Class<?> forgeRegistries = Class.forName(
                        "net.minecraftforge.registries.ForgeRegistries",
                        false,
                        minecraftLoader
                );
                Object resolvedForgeBlocks = forgeRegistries.getField("BLOCKS").get(null);
                Class<?> forgeRegistryInterface = Class.forName(
                        "net.minecraftforge.registries.IForgeRegistry",
                        false,
                        minecraftLoader
                );
                Method resolvedGetDelegate = forgeRegistryInterface.getMethod("getDelegate", Object.class);
                resolvedGetDelegate.trySetAccessible();
                forgeBlockRegistry = resolvedForgeBlocks;
                getDelegate = resolvedGetDelegate;
            } catch (ReflectiveOperationException ignored) {
            }
            return new RegistryAccessors(
                    idMapperConstructor,
                    addMapping,
                    byId,
                    blockRegistry,
                    getId,
                    holderClass,
                    holderValue,
                    forgeBlockRegistry,
                    getDelegate
            );
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to resolve Minecraft block registry accessors", exception);
        }
    }

    private static Object resolveBlockRegistry(ClassLoader minecraftLoader) throws ReflectiveOperationException {
        try {
            Class<?> registries = Class.forName(
                    "net.minecraft.core.registries.BuiltInRegistries",
                    false,
                    minecraftLoader
            );
            return registries.getField("BLOCK").get(null);
        } catch (ClassNotFoundException ignored) {
            Class<?> registry = Class.forName(
                    "net.minecraft.core.Registry",
                    false,
                    minecraftLoader
            );
            return registry.getField("BLOCK").get(null);
        }
    }

    private static Method resolveGetId(Object blockRegistry, ClassLoader minecraftLoader) {
        try {
            Class<?> idMapClass = Class.forName("net.minecraft.core.IdMap", false, minecraftLoader);
            if (idMapClass.isInstance(blockRegistry)) {
                Method method = idMapClass.getMethod("getId", Object.class);
                method.trySetAccessible();
                return method;
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return findGetId(blockRegistry.getClass());
    }

    private static Method findGetId(Class<?> registryClass) {
        for (Method method : registryClass.getMethods()) {
            //? if forge {
            /*if (net.rasanovum.roxy.loader.RoxyMappings.runtimeMethodMatches(method, "getId")
            *///?} else {
            if (method.getName().equals("getId")
            //?}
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
            Method getId,
            Class<?> holderClass,
            Method holderValue,
            Object forgeBlockRegistry,
            Method getDelegate
    ) {
    }
}
