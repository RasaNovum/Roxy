package net.rasanovum.roxy.compat;

import net.rasanovum.roxy.core.RoxyPlatform;
import net.rasanovum.roxy.util.RoxyReflection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RoxyCreateStaticModelCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String CREATE = "com.simibubi.create";
    private static final int MAX_MODELS = 512;
    private static final Map<Key, Object> WRAPPERS = new LinkedHashMap<>(32, .75f, true);
    private static final Map<Object, Map<Object, List<?>>> GEOMETRY = new LinkedHashMap<>(32, .75f, true);
    private static volatile Access access;
    private static volatile boolean integrationFailureLogged;

    private RoxyCreateStaticModelCompat() {
    }

    public static synchronized void clear() {
        WRAPPERS.clear();
        GEOMETRY.clear();
    }

    public static Object wrap(Object state, Object model) {
        if (state == null || model == null || !RoxyPlatform.isModLoaded("create") || !isBelt(state)) return model;
        synchronized (RoxyCreateStaticModelCompat.class) {
            Key key = new Key(model, stateKey(state));
            Object cached = WRAPPERS.get(key);
            if (cached != null) return cached;
            Class<?> bakedModel = findBakedModel(model.getClass());
            if (bakedModel == null || !bakedModel.isInterface()) return model;
            Object wrapper = Proxy.newProxyInstance(
                    bakedModel.getClassLoader(),
                    new Class<?>[]{bakedModel},
                    new Handler(state, model)
            );
            WRAPPERS.put(key, wrapper);
            while (WRAPPERS.size() > MAX_MODELS) {
                WRAPPERS.remove(WRAPPERS.keySet().iterator().next());
            }
            return wrapper;
        }
    }

    private static boolean isBelt(Object state) {
        try {
            Method getBlock = RoxyReflection.findMethod(
                    state.getClass(),
                    RoxyPlatform.resolveRuntimeMethodName(state.getClass(), "getBlock")
            );
            Object block = getBlock.invoke(state);
            return block != null && block.getClass().getName().equals(CREATE + ".content.kinetics.belt.BeltBlock");
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private static String stateKey(Object state) {
        try {
            Method getValues = RoxyReflection.findMethod(
                    state.getClass(),
                    RoxyPlatform.resolveRuntimeMethodName(state.getClass(), "getValues")
            );
            Object values = getValues.invoke(state);
            StringBuilder key = new StringBuilder(state.getClass().getName());
            for (Object entryObject : ((Map<?, ?>) values).entrySet()) {
                Map.Entry<?, ?> entry = (Map.Entry<?, ?>) entryObject;
                key.append('|').append(entry.getKey()).append('=').append(entry.getValue());
            }
            return key.toString();
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return state.toString();
        }
    }

    private static Class<?> findBakedModel(Class<?> modelClass) {
        String target = RoxyPlatform.resolveRuntimeClassName("net.minecraft.client.resources.model.BakedModel");
        for (Class<?> type = modelClass; type != null; type = type.getSuperclass()) {
            for (Class<?> iface : type.getInterfaces()) {
                if (iface.getName().equals(target)) return iface;
            }
        }
        return null;
    }

    private static Access access(ClassLoader loader) throws ReflectiveOperationException {
        Access current = access;
        if (current != null) return current;
        synchronized (RoxyCreateStaticModelCompat.class) {
            current = access;
            if (current != null) return current;
            ClassLoader effective = loader != null ? loader : RoxyCreateStaticModelCompat.class.getClassLoader();
            Class<?> beltRenderer = Class.forName(CREATE + ".content.kinetics.belt.BeltRenderer", false, effective);
            Class<?> partial = resolvePartialModelClass(effective);
            Method partialFor = beltRenderer.getMethod("getBeltPartial", boolean.class, boolean.class, boolean.class, boolean.class);
            Method partialGet = partial.getMethod("get");
            Class<?> blockState = Class.forName(RoxyPlatform.resolveRuntimeClassName("net.minecraft.world.level.block.state.BlockState"), false, effective);
            Class<?> direction = Class.forName(RoxyPlatform.resolveRuntimeClassName("net.minecraft.core.Direction"), false, effective);
            Class<?> random = Class.forName(RoxyPlatform.resolveRuntimeClassName("net.minecraft.util.RandomSource"), false, effective);
            Class<?> bakedQuad = Class.forName(RoxyPlatform.resolveRuntimeClassName("net.minecraft.client.renderer.block.model.BakedQuad"), false, effective);
            Class<?> bakedModel = Class.forName(RoxyPlatform.resolveRuntimeClassName("net.minecraft.client.resources.model.BakedModel"), false, effective);
            String getQuadsName = RoxyPlatform.resolveRuntimeMethodName(bakedModel, "getQuads", blockState, direction, random);
            Method getQuads = bakedModel.getMethod(getQuadsName, blockState, direction, random);
            QuadCtor quadCtor = findQuadConstructor(bakedQuad, effective);
            Object[] enumDirections = direction.getEnumConstants();
            Object[] directions = Arrays.copyOf(enumDirections, enumDirections.length + 1);
            directions[directions.length - 1] = null;
            Method quadAo = quadCtor.sixArgs ? tryFindMethod(bakedQuad, "hasAmbientOcclusion") : null;
            current = new Access(
                    partialFor,
                    partialGet,
                    getQuads,
                    getQuadsName,
                    quadCtor,
                    directions,
                    enumDirections,
                    RoxyReflection.findMethod(bakedQuad, RoxyPlatform.resolveRuntimeMethodName(bakedQuad, "getVertices")),
                    RoxyReflection.findMethod(bakedQuad, RoxyPlatform.resolveRuntimeMethodName(bakedQuad, "getTintIndex")),
                    RoxyReflection.findMethod(bakedQuad, RoxyPlatform.resolveRuntimeMethodName(bakedQuad, "getDirection")),
                    RoxyReflection.findMethod(bakedQuad, RoxyPlatform.resolveRuntimeMethodName(bakedQuad, "getSprite")),
                    RoxyReflection.findMethod(bakedQuad, RoxyPlatform.resolveRuntimeMethodName(bakedQuad, "isShade")),
                    quadAo,
                    RoxyReflection.findMethod(direction, RoxyPlatform.resolveRuntimeMethodName(direction, "getStepX")),
                    RoxyReflection.findMethod(direction, RoxyPlatform.resolveRuntimeMethodName(direction, "getStepY")),
                    RoxyReflection.findMethod(direction, RoxyPlatform.resolveRuntimeMethodName(direction, "getStepZ"))
            );
            access = current;
            return current;
        }
    }

    private static Class<?> resolvePartialModelClass(ClassLoader loader) throws ClassNotFoundException {
        try {
            return Class.forName("dev.engine_room.flywheel.lib.model.baked.PartialModel", false, loader);
        } catch (ClassNotFoundException ignored) {
            return Class.forName("com.jozufozu.flywheel.core.PartialModel", false, loader);
        }
    }

    private static Method tryFindMethod(Class<?> owner, String mojmapName) {
        try {
            return RoxyReflection.findMethod(owner, RoxyPlatform.resolveRuntimeMethodName(owner, mojmapName));
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static QuadCtor findQuadConstructor(Class<?> quad, ClassLoader loader) throws ReflectiveOperationException {
        Class<?> direction = Class.forName(RoxyPlatform.resolveRuntimeClassName("net.minecraft.core.Direction"), false, loader);
        Class<?> sprite = Class.forName(RoxyPlatform.resolveRuntimeClassName("net.minecraft.client.renderer.texture.TextureAtlasSprite"), false, loader);
        Constructor<?> fiveArg = null;
        for (Constructor<?> constructor : quad.getConstructors()) {
            Class<?>[] types = constructor.getParameterTypes();
            if (types.length == 6 && types[0] == int[].class && types[1] == int.class
                    && types[2] == direction && types[3] == sprite
                    && types[4] == boolean.class && types[5] == boolean.class) {
                return new QuadCtor(constructor, true);
            }
            if (types.length == 5 && types[0] == int[].class && types[1] == int.class
                    && types[2] == direction && types[3] == sprite
                    && types[4] == boolean.class) {
                fiveArg = constructor;
            }
        }
        if (fiveArg != null) return new QuadCtor(fiveArg, false);
        throw new NoSuchMethodException("BakedQuad constructor");
    }

    private static List<?> staticQuads(Object state, Object random) {
        try {
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            if (loader == null) loader = RoxyCreateStaticModelCompat.class.getClassLoader();
            Access api = access(loader);
            Map<String, String> values = values(state);
            String part = values.get("part");
            String slope = values.get("slope");
            String facing = values.get("facing");
            if (part == null || slope == null || facing == null) return List.of();
            boolean diagonal = "upward".equals(slope) || "downward".equals(slope);
            boolean start = "start".equals(part);
            boolean end = "end".equals(part);
            List<Object> result = new ArrayList<>();
            addPartial(result, api, state, random, diagonal, start, end, false, facing, slope);
            if (!diagonal) addPartial(result, api, state, random, diagonal, start, end, true, facing, slope);
            return Collections.unmodifiableList(result);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            if (!integrationFailureLogged) {
                integrationFailureLogged = true;
                LOGGER.warn("Create static LOD geometry is unavailable; preserving the native Voxy model", failure);
            }
            return List.of();
        }
    }

    private static void addPartial(List<Object> result, Access api, Object state, Object random,
                                   boolean diagonal, boolean start, boolean end, boolean bottom,
                                   String facing, String slope) throws ReflectiveOperationException {
        Object partial = api.partialFor.invoke(null, diagonal, start, end, bottom);
        Object baked = api.partialGet.invoke(partial);
        if (baked == null) return;
        for (Object direction : api.directions) {
            List<?> quads = (List<?>) api.getQuads.invoke(baked, state, direction, random);
            for (Object quad : quads) result.add(transform(quad, facing, slope, api));
        }
    }

    private static Object transform(Object quad, String facing, String slope, Access api) throws ReflectiveOperationException {
        int[] original = (int[]) api.quadVertices.invoke(quad);
        int[] copy = original.clone();
        float x = ("upward".equals(slope) || "downward".equals(slope)) ? 90 : 0;
        if ("downward".equals(slope)) x += 180;
        if ("sideways".equals(slope)) x += 90;
        float y = switch (facing) {
            case "south" -> 0;
            case "west" -> 90;
            case "north" -> 180;
            default -> 270;
        };
        if (("upward".equals(slope) || "downward".equals(slope)) ^ ("east".equals(facing) || "west".equals(facing))) {
            if (!"downward".equals(slope)) y += 180;
        }
        if ("sideways".equals(slope) && ("north".equals(facing) || "south".equals(facing))) y += 180;
        if ("vertical".equals(slope) && ("east".equals(facing) || "west".equals(facing))) y += 90;
        float z = ("sideways".equals(slope) || ("vertical".equals(slope) && ("east".equals(facing) || "west".equals(facing)))) ? 90 : 0;
        int stride = copy.length / 4;
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * stride;
            float[] p = rotate(Float.intBitsToFloat(copy[offset]), Float.intBitsToFloat(copy[offset + 1]),
                    Float.intBitsToFloat(copy[offset + 2]), x, y, z);
            copy[offset] = Float.floatToRawIntBits(p[0]);
            copy[offset + 1] = Float.floatToRawIntBits(p[1]);
            copy[offset + 2] = Float.floatToRawIntBits(p[2]);
            if (stride >= 8) {
                int packed = copy[offset + stride - 1];
                float[] normal = rotateVector((byte) packed / 127f, (byte) (packed >> 8) / 127f,
                        (byte) (packed >> 16) / 127f, x, y, z);
                int nx = Math.max(-127, Math.min(127, Math.round(normal[0] * 127f)));
                int ny = Math.max(-127, Math.min(127, Math.round(normal[1] * 127f)));
                int nz = Math.max(-127, Math.min(127, Math.round(normal[2] * 127f)));
                copy[offset + stride - 1] = (packed & 0xFF000000) | (nx & 0xFF)
                        | ((ny & 0xFF) << 8) | ((nz & 0xFF) << 16);
            }
        }
        int tint = (int) api.quadTintIndex.invoke(quad);
        Object direction = rotateDirection(api.quadDirection.invoke(quad), x, y, z, api);
        Object sprite = api.quadSprite.invoke(quad);
        boolean shade = (Boolean) api.quadShade.invoke(quad);
        if (api.quadCtor.sixArgs) {
            boolean ao = api.quadAo == null || Boolean.TRUE.equals(api.quadAo.invoke(quad));
            return api.quadCtor.constructor.newInstance(copy, tint, direction, sprite, shade, ao);
        }
        return api.quadCtor.constructor.newInstance(copy, tint, direction, sprite, shade);
    }

    private static Object rotateDirection(Object direction, float xDegrees, float yDegrees, float zDegrees, Access api)
            throws ReflectiveOperationException {
        if (direction == null) return null;
        float[] rotated = rotateVector(((Number) api.stepX.invoke(direction)).floatValue(),
                ((Number) api.stepY.invoke(direction)).floatValue(),
                ((Number) api.stepZ.invoke(direction)).floatValue(), xDegrees, yDegrees, zDegrees);
        Object best = direction;
        float score = -Float.MAX_VALUE;
        for (Object candidate : api.enumDirections) {
            float dot = rotated[0] * ((Number) api.stepX.invoke(candidate)).floatValue()
                    + rotated[1] * ((Number) api.stepY.invoke(candidate)).floatValue()
                    + rotated[2] * ((Number) api.stepZ.invoke(candidate)).floatValue();
            if (dot > score) {
                score = dot;
                best = candidate;
            }
        }
        return best;
    }

    private static float[] rotate(float x, float y, float z, float xDegrees, float yDegrees, float zDegrees) {
        float[] result = rotateVector(x - .5f, y - .5f, z - .5f, xDegrees, yDegrees, zDegrees);
        return new float[]{result[0] + .5f, result[1] + .5f, result[2] + .5f};
    }

    private static float[] rotateVector(float x, float y, float z, float xDegrees, float yDegrees, float zDegrees) {
        double xr = Math.toRadians(xDegrees), yr = Math.toRadians(yDegrees), zr = Math.toRadians(zDegrees);
        float cy = (float) Math.cos(xr), sy = (float) Math.sin(xr);
        float ny = y * cy - z * sy, nz = y * sy + z * cy;
        float cx = (float) Math.cos(yr), sx = (float) Math.sin(yr);
        float nx = x * cx + nz * sx;
        nz = -x * sx + nz * cx;
        float cz = (float) Math.cos(zr), sz = (float) Math.sin(zr);
        return new float[]{nx * cz - ny * sz, nx * sz + ny * cz, nz};
    }

    private static Map<String, String> values(Object state) throws ReflectiveOperationException {
        Map<String, String> values = new LinkedHashMap<>();
        Method getValues = RoxyReflection.findMethod(
                state.getClass(),
                RoxyPlatform.resolveRuntimeMethodName(state.getClass(), "getValues")
        );
        Map<?, ?> map = (Map<?, ?>) getValues.invoke(state);
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object property = entry.getKey();
            Method getName = RoxyReflection.findMethod(
                    property.getClass(),
                    RoxyPlatform.resolveRuntimeMethodName(property.getClass(), "getName")
            );
            String name = (String) getName.invoke(property);
            values.put(name, entry.getValue().toString().toLowerCase(Locale.ROOT));
        }
        return values;
    }

    private record Key(Object model, String state) {
    }

    private record QuadCtor(Constructor<?> constructor, boolean sixArgs) {
    }

    private record Access(
            Method partialFor,
            Method partialGet,
            Method getQuads,
            String getQuadsName,
            QuadCtor quadCtor,
            Object[] directions,
            Object[] enumDirections,
            Method quadVertices,
            Method quadTintIndex,
            Method quadDirection,
            Method quadSprite,
            Method quadShade,
            Method quadAo,
            Method stepX,
            Method stepY,
            Method stepZ
    ) {
    }

    private static final class Handler implements InvocationHandler {
        private final Object state;
        private final Object delegate;

        private Handler(Object state, Object delegate) {
            this.state = state;
            this.delegate = delegate;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            Object result;
            try {
                result = method.invoke(delegate, args);
            } catch (InvocationTargetException exception) {
                throw exception.getCause() != null ? exception.getCause() : exception;
            }
            String methodName = method.getName();
            Access current = access;
            boolean isGetQuads = "getQuads".equals(methodName)
                    || (current != null && current.getQuadsName.equals(methodName))
                    || "method_4707".equals(methodName);
            if (!isGetQuads || args == null
                    || (args.length != 3 && args.length != 5) || !(result instanceof List<?> base)) {
                return result;
            }
            Object random = args[2];
            List<?> extra = geometry(state, random);
            if (extra.isEmpty()) return result;
            Object direction = args[1];
            List<Object> merged = new ArrayList<>(base.size() + extra.size());
            merged.addAll(base);
            if (direction == null) merged.addAll(extra);
            return merged;
        }
    }

    private static List<?> geometry(Object state, Object random) {
        synchronized (RoxyCreateStaticModelCompat.class) {
            Object randomKey = random == null ? Void.class : random.getClass();
            Map<Object, List<?>> byRandom = GEOMETRY.computeIfAbsent(state, ignored -> new IdentityHashMap<>());
            List<?> cached = byRandom.get(randomKey);
            if (cached != null) return cached;
            List<?> result = staticQuads(state, random);
            byRandom.put(randomKey, result);
            while (GEOMETRY.size() > MAX_MODELS) GEOMETRY.remove(GEOMETRY.keySet().iterator().next());
            return result;
        }
    }
}
