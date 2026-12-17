package net.rasanovum.roxy.compat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class RoxyVertigoCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String VERTIGO_API_CLASS = "builderb0y.vertigo.api.VertigoAPI";
    private static final String VERTIGO_CLIENT_EVENTS_CLASS = "builderb0y.vertigo.api.VertigoClientEvents";
    private static final String CLIENT_TICK_EVENTS_CLASS = "net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents";
    static final int MAX_INGEST_PER_TICK = 512;
    static final int PENDING_WAIT_TICKS = 4;

    private static volatile boolean vertigoAbsent;
    private static volatile boolean initFailed;
    private static volatile Handles handles;
    private static volatile boolean listenersRegistered;
    private static final SectionTracker TRACKER = new SectionTracker();
    private static WeakReference<Object> trackedLevel = new WeakReference<>(null);
    private static boolean loggedError;

    private RoxyVertigoCompat() {
    }

    public static boolean shouldIngestSection(Object section, int sectionX, int sectionY, int sectionZ) {
        if (vertigoAbsent || initFailed) return true;
        Handles resolved = resolveHandles(section == null ? null : section.getClass().getClassLoader());
        if (resolved == null) return true;
        try {
            Object minecraft = resolved.minecraftGetInstance.invoke(null);
            if (minecraft == null) return true;
            if (!Boolean.TRUE.equals(resolved.isSameThread.invoke(minecraft))) return true;
            Object level = resolved.minecraftLevel.get(minecraft);
            syncLevel(level);
            if (level == null) return true;
            Object player = resolved.minecraftPlayer.get(minecraft);
            if (player == null) return true;
            if (!Boolean.TRUE.equals(resolved.isTrackingSections.invoke(null, player))) return true;
            ensureListenersRegistered(resolved);
            boolean loaded = Boolean.TRUE.equals(resolved.isSectionLoaded.invoke(null, player, sectionX, sectionY, sectionZ));
            return TRACKER.shouldIngest(sectionX, sectionY, sectionZ, loaded);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logOnce("Failed to query Vertigo section state for Voxy ingestion", exception);
            return true;
        }
    }

    public static void tick() {
        if (vertigoAbsent || initFailed) return;
        Handles resolved = resolveHandles(null);
        if (resolved == null) return;
        onClientTick(resolved);
    }

    public static void reset() {
        if (vertigoAbsent || initFailed) return;
        Handles resolved = handles;
        if (resolved == null) {
            TRACKER.clear();
            trackedLevel = new WeakReference<>(null);
            return;
        }
        try {
            Object minecraft = resolved.minecraftGetInstance.invoke(null);
            if (minecraft != null && Boolean.TRUE.equals(resolved.isSameThread.invoke(minecraft))) {
                TRACKER.clear();
                trackedLevel = new WeakReference<>(null);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
        }
    }

    private static void onSectionLoaded(Handles resolved, int sectionX, int sectionY, int sectionZ) {
        try {
            Object minecraft = resolved.minecraftGetInstance.invoke(null);
            if (minecraft == null || !Boolean.TRUE.equals(resolved.isSameThread.invoke(minecraft))) return;
            Object level = resolved.minecraftLevel.get(minecraft);
            syncLevel(level);
            if (level == null) return;
            Object player = resolved.minecraftPlayer.get(minecraft);
            if (player == null || !Boolean.TRUE.equals(resolved.isTrackingSections.invoke(null, player))) return;
            TRACKER.onSectionLoaded(sectionX, sectionY, sectionZ);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logOnce("Failed handling Vertigo section load for Voxy", exception);
        }
    }

    private static void onSectionUnloaded(Handles resolved, int sectionX, int sectionY, int sectionZ) {
        try {
            Object minecraft = resolved.minecraftGetInstance.invoke(null);
            if (minecraft == null || !Boolean.TRUE.equals(resolved.isSameThread.invoke(minecraft))) return;
            Object level = resolved.minecraftLevel.get(minecraft);
            syncLevel(level);
            if (level == null) return;
            Object player = resolved.minecraftPlayer.get(minecraft);
            if (player == null || !Boolean.TRUE.equals(resolved.isTrackingSections.invoke(null, player))) return;
            boolean stillLoaded = Boolean.TRUE.equals(resolved.isSectionLoaded.invoke(null, player, sectionX, sectionY, sectionZ));
            TRACKER.onSectionUnloaded(
                    sectionX,
                    sectionY,
                    sectionZ,
                    stillLoaded,
                    () -> ingestSectionNow(resolved, level, sectionX, sectionY, sectionZ)
            );
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logOnce("Failed handling Vertigo section unload for Voxy", exception);
        }
    }

    private static void onClientTick(Handles resolved) {
        try {
            Object minecraft = resolved.minecraftGetInstance.invoke(null);
            if (minecraft == null || !Boolean.TRUE.equals(resolved.isSameThread.invoke(minecraft))) return;
            Object level = resolved.minecraftLevel.get(minecraft);
            syncLevel(level);
            if (level == null) return;
            Object player = resolved.minecraftPlayer.get(minecraft);
            if (player == null || !Boolean.TRUE.equals(resolved.isTrackingSections.invoke(null, player))) {
                TRACKER.clear();
                return;
            }
            ensureListenersRegistered(resolved);
            TRACKER.drainTick(
                    (x, y, z) -> isSectionLoadedSafe(resolved, player, x, y, z),
                    (x, y, z) -> ingestSectionNow(resolved, level, x, y, z),
                    MAX_INGEST_PER_TICK
            );
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logOnce("Failed flushing Vertigo pending sections for Voxy", exception);
        }
    }

    private static boolean isSectionLoadedSafe(Handles resolved, Object player, int x, int y, int z) {
        try {
            return Boolean.TRUE.equals(resolved.isSectionLoaded.invoke(null, player, x, y, z));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logOnce("Failed querying Vertigo section load state", exception);
            return false;
        }
    }

    private static void ingestSectionNow(Handles resolved, Object level, int sectionX, int sectionY, int sectionZ) {
        try {
            if (resolved.voxyGetInstance.invoke(null) == null) return;
            if (resolved.voxyConfigField != null) {
                Object config = resolved.voxyConfigField.get(null);
                if (config == null) return;
                if (resolved.voxyEnabledField != null && !resolved.voxyEnabledField.getBoolean(config)) return;
                if (resolved.voxyIngestEnabledField != null && !resolved.voxyIngestEnabledField.getBoolean(config)) return;
            }
            Object chunkSource = resolved.getChunkSource.invoke(level);
            if (chunkSource == null) return;
            Object chunk = resolved.getChunkNow.invoke(chunkSource, sectionX, sectionZ);
            if (chunk == null) return;
            int index = ((Number) resolved.getSectionIndexFromSectionY.invoke(chunk, sectionY)).intValue();
            Object[] sections = (Object[]) resolved.getSections.invoke(chunk);
            if (sections == null || index < 0 || index >= sections.length) return;
            Object section = sections[index];
            if (section == null) return;
            Object worldId = resolved.worldIdentifierOf.invoke(null, level);
            if (worldId == null) return;

            Object blockLight = null;
            Object skyLight = null;
            Object lightEngine = resolved.getLightEngine.invoke(level);
            if (lightEngine != null) {
                Object sectionPos = resolved.sectionPosOf.invoke(null, sectionX, sectionY, sectionZ);
                Object blockListener = resolved.getLayerListener.invoke(lightEngine, resolved.blockLightLayer);
                if (blockListener != null) {
                    Object rawBlock = resolved.getDataLayerData.invoke(blockListener, sectionPos);
                    if (rawBlock != null) blockLight = resolved.dataLayerCopy.invoke(rawBlock);
                }
                Object skyListener = resolved.getLayerListener.invoke(lightEngine, resolved.skyLightLayer);
                if (skyListener != null) {
                    Object rawSky = resolved.getDataLayerData.invoke(skyListener, sectionPos);
                    if (rawSky != null) skyLight = resolved.dataLayerCopy.invoke(rawSky);
                }
            }
            resolved.rawIngest.invoke(null, worldId, section, sectionX, sectionY, sectionZ, blockLight, skyLight);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logOnce("Failed ingesting Vertigo section into Voxy", exception);
        }
    }

    private static void syncLevel(Object level) {
        if (level != trackedLevel.get()) {
            TRACKER.clear();
            trackedLevel = new WeakReference<>(level);
        }
    }

    private static Handles resolveHandles(ClassLoader hintLoader) {
        Handles cached = handles;
        if (cached != null || vertigoAbsent || initFailed) return cached;
        synchronized (RoxyVertigoCompat.class) {
            cached = handles;
            if (cached != null || vertigoAbsent || initFailed) return cached;
            ClassLoader[] candidates = {
                    hintLoader,
                    Thread.currentThread().getContextClassLoader(),
                    RoxyVertigoCompat.class.getClassLoader()
            };
            Class<?> vertigoApi = null;
            ClassLoader resolvedLoader = null;
            boolean sawGameLoader = false;
            for (ClassLoader candidate : candidates) {
                if (candidate == null) continue;
                Class<?> found = tryLoadClass(VERTIGO_API_CLASS, candidate);
                if (found != null) {
                    vertigoApi = found;
                    resolvedLoader = candidate;
                    break;
                }
                if (!sawGameLoader && (tryLoadClass("net.minecraft.client.Minecraft", candidate) != null
                        || tryLoadClass("net.minecraft.class_310", candidate) != null)) {
                    sawGameLoader = true;
                }
            }
            if (vertigoApi == null) {
                if (sawGameLoader) {
                    vertigoAbsent = true;
                }
                return null;
            }
            try {
                ClassLoader gameLoader = vertigoApi.getClassLoader() != null ? vertigoApi.getClassLoader() : resolvedLoader;
                cached = Handles.resolve(vertigoApi, gameLoader);
                handles = cached;
                LOGGER.info("Enabled Roxy Vertigo section ingestion compatibility");
                return cached;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
                initFailed = true;
                LOGGER.warn("Failed to initialize Roxy Vertigo compatibility; falling back to default Voxy ingestion", exception);
                return null;
            }
        }
    }

    private static void ensureListenersRegistered(Handles resolved) {
        if (listenersRegistered) return;
        synchronized (RoxyVertigoCompat.class) {
            if (listenersRegistered) return;
            listenersRegistered = true;
            try {
                registerVertigoEvents(resolved);
                registerClientTickEvent(resolved);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
                LOGGER.warn("Failed to register Vertigo client section listeners for Voxy", exception);
            }
        }
    }

    private static void registerVertigoEvents(Handles resolved) throws ReflectiveOperationException {
        Class<?> eventsClass = Class.forName(VERTIGO_CLIENT_EVENTS_CLASS, true, resolved.loader);
        Object sectionLoaded = eventsClass.getField("SECTION_LOADED").get(null);
        Object sectionUnloaded = eventsClass.getField("SECTION_UNLOADED").get(null);
        Class<?> loadInterface = Class.forName(VERTIGO_CLIENT_EVENTS_CLASS + "$Load", true, resolved.loader);
        Class<?> unloadInterface = Class.forName(VERTIGO_CLIENT_EVENTS_CLASS + "$Unload", true, resolved.loader);

        Object loadProxy = Proxy.newProxyInstance(
                resolved.loader,
                new Class<?>[]{loadInterface},
                sectionCallbackHandler((x, y, z) -> onSectionLoaded(resolved, x, y, z))
        );
        Object unloadProxy = Proxy.newProxyInstance(
                resolved.loader,
                new Class<?>[]{unloadInterface},
                sectionCallbackHandler((x, y, z) -> onSectionUnloaded(resolved, x, y, z))
        );
        sectionLoaded.getClass().getMethod("register", Object.class).invoke(sectionLoaded, loadProxy);
        sectionUnloaded.getClass().getMethod("register", Object.class).invoke(sectionUnloaded, unloadProxy);
    }

    private static void registerClientTickEvent(Handles resolved) {
        Class<?> tickEventsClass = tryLoadClass(CLIENT_TICK_EVENTS_CLASS, resolved.loader);
        if (tickEventsClass == null) return;
        try {
            Object endTickEvent = tickEventsClass.getField("END_CLIENT_TICK").get(null);
            Class<?> endTickInterface = Class.forName(CLIENT_TICK_EVENTS_CLASS + "$EndTick", true, resolved.loader);
            Object tickProxy = Proxy.newProxyInstance(
                    resolved.loader,
                    new Class<?>[]{endTickInterface},
                    (proxy, method, args) -> {
                        if (method.getDeclaringClass() == Object.class) {
                            return handleObjectMethod(proxy, method, args);
                        }
                        onClientTick(resolved);
                        return null;
                    }
            );
            endTickEvent.getClass().getMethod("register", Object.class).invoke(endTickEvent, tickProxy);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            LOGGER.debug("Could not register Fabric ClientTickEvents.END_CLIENT_TICK for Vertigo compatibility", exception);
        }
    }

    private static InvocationHandler sectionCallbackHandler(SectionConsumer consumer) {
        return (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return handleObjectMethod(proxy, method, args);
            }
            if (args != null && args.length == 3
                    && args[0] instanceof Number x
                    && args[1] instanceof Number y
                    && args[2] instanceof Number z) {
                consumer.accept(x.intValue(), y.intValue(), z.intValue());
            }
            return null;
        };
    }

    private static Object handleObjectMethod(Object proxy, Method method, Object[] args) {
        return switch (method.getName()) {
            case "toString" -> "RoxyVertigoCompatListener";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> args != null && args.length == 1 && proxy == args[0];
            default -> null;
        };
    }

    private static Class<?> tryLoadClass(String name, ClassLoader loader) {
        try {
            return Class.forName(name, false, loader);
        } catch (ClassNotFoundException | LinkageError ignored) {
            return null;
        }
    }

    private static Class<?> loadFirstClass(ClassLoader loader, String... names) throws ClassNotFoundException {
        for (String name : names) {
            Class<?> found = tryLoadClass(name, loader);
            if (found != null) return found;
        }
        throw new ClassNotFoundException(names[0]);
    }

    private static Method findMethod(Class<?> owner, Class<?>[] params, String... names) throws NoSuchMethodException {
        for (String name : names) {
            try {
                Method method = owner.getMethod(name, params);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
            }
            for (Class<?> current = owner; current != null; current = current.getSuperclass()) {
                try {
                    Method method = current.getDeclaredMethod(name, params);
                    method.setAccessible(true);
                    return method;
                } catch (NoSuchMethodException ignored) {
                }
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + names[0]);
    }

    private static Method findMethodByArity(Class<?> owner, String name, int paramCount, boolean lastThreeInts)
            throws NoSuchMethodException {
        for (Method method : owner.getMethods()) {
            if (!method.getName().equals(name)) continue;
            Class<?>[] params = method.getParameterTypes();
            if (params.length != paramCount) continue;
            if (lastThreeInts && (params[paramCount - 3] != int.class
                    || params[paramCount - 2] != int.class
                    || params[paramCount - 1] != int.class)) {
                continue;
            }
            method.setAccessible(true);
            return method;
        }
        throw new NoSuchMethodException(owner.getName() + "." + name + "/" + paramCount);
    }

    private static Field findField(Class<?> owner, String... names) throws NoSuchFieldException {
        for (String name : names) {
            for (Class<?> current = owner; current != null; current = current.getSuperclass()) {
                try {
                    Field field = current.getDeclaredField(name);
                    field.setAccessible(true);
                    return field;
                } catch (NoSuchFieldException ignored) {
                }
            }
        }
        throw new NoSuchFieldException(owner.getName() + "." + names[0]);
    }

    private static Field tryFindField(Class<?> owner, String name) {
        if (owner == null) return null;
        try {
            Field field = owner.getField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException ignored) {
            return null;
        }
    }

    private static void logOnce(String message, Throwable exception) {
        if (!loggedError) {
            loggedError = true;
            LOGGER.warn(message, exception);
        }
    }

    static long packSectionPos(int x, int y, int z) {
        return (((long) x & 0x3FFFFFL) << 42)
                | ((long) y & 0xFFFFFL)
                | (((long) z & 0x3FFFFFL) << 20);
    }

    static int unpackX(long packed) {
        return (int) (packed >> 42);
    }

    static int unpackY(long packed) {
        return (int) (packed << 44 >> 44);
    }

    static int unpackZ(long packed) {
        return (int) (packed << 22 >> 42);
    }

    @FunctionalInterface
    interface SectionPredicate {
        boolean test(int x, int y, int z);
    }

    @FunctionalInterface
    interface SectionConsumer {
        void accept(int x, int y, int z);
    }

    static final class SectionTracker {
        private final Map<Long, Integer> pendingIngest = new LinkedHashMap<>();
        private final Set<Long> unloadedSections = new HashSet<>();
        private boolean bypassing;
        private long bypassKey;

        boolean shouldIngest(int x, int y, int z, boolean vertigoLoaded) {
            long key = packSectionPos(x, y, z);
            if (bypassing && bypassKey == key) return true;
            if (unloadedSections.contains(key)) return false;
            return vertigoLoaded;
        }

        void onSectionLoaded(int x, int y, int z) {
            long key = packSectionPos(x, y, z);
            unloadedSections.remove(key);
            pendingIngest.put(key, PENDING_WAIT_TICKS);
        }

        void onSectionUnloaded(int x, int y, int z, boolean stillLoadedInApi, Runnable ingestNow) {
            long key = packSectionPos(x, y, z);
            pendingIngest.remove(key);
            if (ingestNow != null) {
                boolean previousBypassing = bypassing;
                long previousBypassKey = bypassKey;
                bypassing = true;
                bypassKey = key;
                try {
                    ingestNow.run();
                } finally {
                    bypassing = previousBypassing;
                    bypassKey = previousBypassKey;
                }
            }
            if (stillLoadedInApi) {
                unloadedSections.add(key);
            } else {
                unloadedSections.remove(key);
            }
        }

        int drainTick(SectionPredicate isLoadedInApi, SectionConsumer ingestSection, int maxPerTick) {
            Iterator<Long> unloadedIt = unloadedSections.iterator();
            while (unloadedIt.hasNext()) {
                long key = unloadedIt.next();
                if (!isLoadedInApi.test(unpackX(key), unpackY(key), unpackZ(key))) {
                    unloadedIt.remove();
                }
            }
            int processed = 0;
            Iterator<Map.Entry<Long, Integer>> pendingIt = pendingIngest.entrySet().iterator();
            while (pendingIt.hasNext() && processed < maxPerTick) {
                Map.Entry<Long, Integer> entry = pendingIt.next();
                long key = entry.getKey();
                if (unloadedSections.contains(key)) {
                    pendingIt.remove();
                    continue;
                }
                int x = unpackX(key);
                int y = unpackY(key);
                int z = unpackZ(key);
                if (!isLoadedInApi.test(x, y, z)) {
                    int remaining = entry.getValue() - 1;
                    if (remaining <= 0) {
                        pendingIt.remove();
                    } else {
                        entry.setValue(remaining);
                    }
                    continue;
                }
                pendingIt.remove();
                ingestSection.accept(x, y, z);
                processed++;
            }
            return processed;
        }

        void clear() {
            pendingIngest.clear();
            unloadedSections.clear();
            bypassing = false;
            bypassKey = 0L;
        }
    }

    private record Handles(
            ClassLoader loader,
            Method isTrackingSections,
            Method isSectionLoaded,
            Method minecraftGetInstance,
            Method isSameThread,
            Field minecraftLevel,
            Field minecraftPlayer,
            Method getChunkSource,
            Method getChunkNow,
            Method getSectionIndexFromSectionY,
            Method getSections,
            Method getLightEngine,
            Method getLayerListener,
            Method getDataLayerData,
            Method dataLayerCopy,
            Method sectionPosOf,
            Object blockLightLayer,
            Object skyLightLayer,
            Method voxyGetInstance,
            Field voxyConfigField,
            Field voxyEnabledField,
            Field voxyIngestEnabledField,
            Method worldIdentifierOf,
            Method rawIngest
    ) {
        private static Handles resolve(Class<?> vertigoApi, ClassLoader loader) throws ReflectiveOperationException {
            Method isTrackingSections = findMethodByArity(vertigoApi, "isTrackingSections", 1, false);
            Method isSectionLoaded = findMethodByArity(vertigoApi, "isSectionLoaded", 4, true);

            Class<?> minecraft = loadFirstClass(loader, "net.minecraft.client.Minecraft", "net.minecraft.class_310");
            Class<?> level = loadFirstClass(loader, "net.minecraft.world.level.Level", "net.minecraft.class_1937");
            Class<?> chunkSource = loadFirstClass(loader, "net.minecraft.world.level.chunk.ChunkSource", "net.minecraft.class_2802");
            Class<?> levelChunk = loadFirstClass(loader, "net.minecraft.world.level.chunk.LevelChunk", "net.minecraft.class_2818");
            Class<?> levelChunkSection = loadFirstClass(loader, "net.minecraft.world.level.chunk.LevelChunkSection", "net.minecraft.class_2826");
            Class<?> lightEngine = loadFirstClass(loader, "net.minecraft.world.level.lighting.LevelLightEngine", "net.minecraft.class_3568");
            Class<?> lightListener = loadFirstClass(loader, "net.minecraft.world.level.lighting.LayerLightEventListener", "net.minecraft.class_3562");
            Class<?> dataLayer = loadFirstClass(loader, "net.minecraft.world.level.chunk.DataLayer", "net.minecraft.class_2804");
            Class<?> lightLayer = loadFirstClass(loader, "net.minecraft.world.level.LightLayer", "net.minecraft.class_1944");
            Class<?> sectionPos = loadFirstClass(loader, "net.minecraft.core.SectionPos", "net.minecraft.class_4076");

            Method minecraftGetInstance = findMethod(minecraft, new Class<?>[0], "getInstance", "method_1551", "m_91087_");
            Method isSameThread = findMethod(minecraft, new Class<?>[0], "isSameThread", "method_18854", "m_18695_");
            Field minecraftLevel = findField(minecraft, "level", "field_1687", "f_91073_");
            Field minecraftPlayer = findField(minecraft, "player", "field_1724", "f_91074_");

            Method getChunkSource = findMethod(level, new Class<?>[0], "getChunkSource", "method_8398", "m_7726_");
            Method getChunkNow = findMethod(chunkSource, new Class<?>[]{int.class, int.class}, "getChunkNow", "method_21730", "m_7131_");
            Method getSectionIndexFromSectionY = findMethod(levelChunk, new Class<?>[]{int.class}, "getSectionIndexFromSectionY", "method_31603", "m_151566_");
            Method getSections = findMethod(levelChunk, new Class<?>[0], "getSections", "method_12006", "m_7103_");
            Method getLightEngine = findMethod(level, new Class<?>[0], "getLightEngine", "method_22336", "m_5518_");
            Method getLayerListener = findMethod(lightEngine, new Class<?>[]{lightLayer}, "getLayerListener", "method_15562", "m_75814_");
            Method getDataLayerData = findMethod(lightListener, new Class<?>[]{sectionPos}, "getDataLayerData", "method_15544", "m_8079_");
            Method dataLayerCopy = findMethod(dataLayer, new Class<?>[0], "copy", "method_12144", "m_62569_");
            Method sectionPosOf = findMethod(sectionPos, new Class<?>[]{int.class, int.class, int.class}, "of", "method_18676", "m_123173_");

            Object blockLightLayer = findField(lightLayer, "BLOCK", "field_9282").get(null);
            Object skyLightLayer = findField(lightLayer, "SKY", "field_9284").get(null);

            Class<?> voxyCommon = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false, loader);
            Method voxyGetInstance = voxyCommon.getMethod("getInstance");

            Class<?> voxyConfig = tryLoadClass("me.cortex.voxy.client.config.VoxyConfig", loader);
            Field voxyConfigField = tryFindField(voxyConfig, "CONFIG");
            Field voxyEnabledField = tryFindField(voxyConfig, "enabled");
            Field voxyIngestEnabledField = tryFindField(voxyConfig, "ingestEnabled");

            Class<?> worldIdentifier = Class.forName("me.cortex.voxy.commonImpl.WorldIdentifier", false, loader);
            Method worldIdentifierOf = worldIdentifier.getMethod("of", level);

            Class<?> ingestService = Class.forName("me.cortex.voxy.common.world.service.VoxelIngestService", false, loader);
            Method rawIngest = ingestService.getMethod(
                    "rawIngest",
                    worldIdentifier,
                    levelChunkSection,
                    int.class,
                    int.class,
                    int.class,
                    dataLayer,
                    dataLayer
            );

            return new Handles(
                    loader,
                    isTrackingSections,
                    isSectionLoaded,
                    minecraftGetInstance,
                    isSameThread,
                    minecraftLevel,
                    minecraftPlayer,
                    getChunkSource,
                    getChunkNow,
                    getSectionIndexFromSectionY,
                    getSections,
                    getLightEngine,
                    getLayerListener,
                    getDataLayerData,
                    dataLayerCopy,
                    sectionPosOf,
                    blockLightLayer,
                    skyLightLayer,
                    voxyGetInstance,
                    voxyConfigField,
                    voxyEnabledField,
                    voxyIngestEnabledField,
                    worldIdentifierOf,
                    rawIngest
            );
        }
    }
}
