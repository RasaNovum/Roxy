package net.rasanovum.roxyhost;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
//? if >=1.21.1 {
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
//?} else {
/*import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
*///?}
//? if <=1.19.2 {
/*import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderList;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.passes.BlockRenderPass;
*///?}
import net.minecraft.core.SectionPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RoxyChunkBoundaryMask {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String NVIDIUM_CLASS = "me.cortex.nvidium.Nvidium";
    private static final String NVIDIUM_RENDERER_GETTER = "me.cortex.nvidium.sodiumCompat.INvidiumWorldRendererGetter";
    private static final String NVIDIUM_WORLD_RENDERER = "me.cortex.nvidium.NvidiumWorldRenderer";
    private static final String NVIDIUM_SECTION_MANAGER = "me.cortex.nvidium.managers.SectionManager";
    private static final Object ACEDIUM_LOCK = new Object();

    private static volatile Field managerField;
    //? if <=1.19.2 {
    /*private static volatile Field renderListField;
    *///?}
    private static volatile boolean acediumChecked;
    private static volatile boolean acediumAvailable;
    private static volatile boolean acediumActiveLogged;
    private static volatile boolean acediumFailureLogged;
    private static volatile Field acediumEnabledField;
    private static volatile Class<?> acediumGetterClass;
    private static volatile Method acediumGetRenderer;
    private static volatile Method acediumGetSectionManager;
    private static volatile Field acediumSection2IdField;
    private static volatile Field acediumHiddenSectionsField;

    private final Object renderer;
    private final Long2IntOpenHashMap positions;
    private final LongOpenHashSet additions;
    private final LongOpenHashSet removals;
    private final LongOpenHashSet visible = new LongOpenHashSet();
    private final LongArrayList obsolete = new LongArrayList();
    private final MethodHandle addPosition;
    private final MethodHandle removePosition;
    private final float clearDepth;
    private Field depthBuffer;
    private MethodHandle clearBuffer;

    public RoxyChunkBoundaryMask(Object renderer) {
        this.renderer = renderer;
        try {
            Class<?> type = renderer.getClass();
            positions = (Long2IntOpenHashMap) field(type, "chunk2idx").get(renderer);
            additions = (LongOpenHashSet) field(type, "addQueue").get(renderer);
            removals = (LongOpenHashSet) field(type, "remQueue").get(renderer);
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            Method addMethod = type.getDeclaredMethod("_addPos", long.class);
            Method removeMethod = type.getDeclaredMethod("_remPos", long.class);
            addMethod.setAccessible(true);
            removeMethod.setAccessible(true);
            addPosition = lookup.unreflect(addMethod)
                    .asType(MethodType.methodType(void.class, Object.class, long.class));
            removePosition = lookup.unreflect(removeMethod)
                    .asType(MethodType.methodType(void.class, Object.class, long.class));
            Object properties = field(type, "properties").get(renderer);
            clearDepth = (float) properties.getClass().getMethod("inverseClearDepth").invoke(properties);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to initialize Voxy's visible chunk boundary", exception);
        }
    }

    public void sync(Object viewport) {
        try {
            Field field = managerField;
            if (field == null) {
                field = field(SodiumWorldRenderer.class, "renderSectionManager");
                managerField = field;
            }
            SodiumWorldRenderer sodium = SodiumWorldRenderer.instanceNullable();
            RenderSectionManager manager = sodium == null ? null : (RenderSectionManager) field.get(sodium);
            syncFromManager(manager, viewport);
        } catch (Error error) {
            throw error;
        } catch (Throwable throwable) {
            throw new IllegalStateException("Unable to synchronize Voxy's visible chunk boundary", throwable);
        }
    }

    void syncFromManager(Object manager, Object viewport) throws Throwable {
        visible.clear();
        if (manager != null && !collectAcediumVisible(manager) && manager instanceof RenderSectionManager sodiumManager) {
            collectSodiumVisible(sodiumManager);
        }
        applyVisible(viewport);
    }

    private void collectSodiumVisible(RenderSectionManager manager) {
        //? if <=1.19.2 {
        /*try {
            Field listField = renderListField;
            if (listField == null) {
                listField = field(RenderSectionManager.class, "chunkRenderList");
                renderListField = listField;
            }
            ChunkRenderList renderList = (ChunkRenderList) listField.get(manager);
            if (renderList != null) {
                for (var entry : renderList.sorted(false)) {
                    for (var section : entry.getValue()) {
                        if (section != null && section.isBuilt() && !section.isDisposed() && hasGeometry(section)) {
                            visible.add(SectionPos.asLong(section.getChunkX(), section.getChunkY(), section.getChunkZ()));
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to read Embeddium chunk render list", exception);
        }
        *///?} else {
        var lists = manager.getRenderLists().iterator(false);
        while (lists.hasNext()) {
            var list = lists.next();
            var sections = list.sectionsWithGeometryIterator(false);
            if (sections == null) continue;
            var region = list.getRegion();
            while (sections.hasNext()) {
                var section = region.getSection(sections.nextByteAsInt());
                if (section != null && section.isBuilt() && !section.isDisposed()) {
                    visible.add(SectionPos.asLong(section.getChunkX(), section.getChunkY(), section.getChunkZ()));
                }
            }
        }
        //?}
    }

    //? if <=1.19.2 {
    /*private static boolean hasGeometry(RenderSection section) {
        for (BlockRenderPass pass : BlockRenderPass.VALUES) {
            if (section.getGraphicsState(pass) != null) return true;
        }
        return false;
    }
    *///?}

    boolean collectAcediumVisible(Object manager) {
        if (!ensureAcediumHandles(manager.getClass().getClassLoader())) return false;
        try {
            if (!acediumEnabledField.getBoolean(null)) return false;
            if (!acediumGetterClass.isInstance(manager)) return false;
            Object nvidiumRenderer = acediumGetRenderer.invoke(manager);
            if (nvidiumRenderer == null) return false;
            Object sectionManager = acediumGetSectionManager.invoke(nvidiumRenderer);
            if (sectionManager == null) return false;
            Long2IntOpenHashMap section2id = (Long2IntOpenHashMap) acediumSection2IdField.get(sectionManager);
            if (section2id == null) return false;
            LongSet hiddenSections = acediumHiddenSectionsField == null
                    ? null
                    : (LongSet) acediumHiddenSectionsField.get(sectionManager);
            if (!acediumActiveLogged) {
                acediumActiveLogged = true;
                LOGGER.info("Roxy: Acedium Sodiumized renderer detected; using Nvidium SectionManager for chunk boundary mask");
            }
            visible.clear();
            var iterator = section2id.keySet().iterator();
            while (iterator.hasNext()) {
                long position = iterator.nextLong();
                if (hiddenSections == null || !hiddenSections.contains(position)) {
                    visible.add(position);
                }
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            visible.clear();
            acediumAvailable = false;
            if (!acediumFailureLogged) {
                acediumFailureLogged = true;
                LOGGER.warn("Roxy: unable to read Acedium chunk sections for boundary mask; falling back to Sodium render lists", exception);
            }
            return false;
        }
    }

    private static boolean ensureAcediumHandles(ClassLoader loader) {
        if (acediumChecked) return acediumAvailable;
        synchronized (ACEDIUM_LOCK) {
            if (acediumChecked) return acediumAvailable;
            boolean available = false;
            try {
                Class<?> nvidiumClass = Class.forName(NVIDIUM_CLASS, false, loader);
                Class<?> getterClass = Class.forName(NVIDIUM_RENDERER_GETTER, false, loader);
                Class<?> worldRendererClass = Class.forName(NVIDIUM_WORLD_RENDERER, false, loader);
                Class<?> sectionManagerClass = Class.forName(NVIDIUM_SECTION_MANAGER, false, loader);
                acediumEnabledField = field(nvidiumClass, "IS_ENABLED");
                acediumGetterClass = getterClass;
                Method getRenderer = getterClass.getMethod("getRenderer");
                getRenderer.setAccessible(true);
                acediumGetRenderer = getRenderer;
                Method getSectionManager = worldRendererClass.getMethod("getSectionManager");
                getSectionManager.setAccessible(true);
                acediumGetSectionManager = getSectionManager;
                acediumSection2IdField = field(sectionManagerClass, "section2id");
                acediumHiddenSectionsField = optionalField(sectionManagerClass, "hiddenSectionKeys");
                available = true;
            } catch (ClassNotFoundException ignored) {
                available = false;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                available = false;
                if (!acediumFailureLogged) {
                    acediumFailureLogged = true;
                    LOGGER.warn("Roxy: unable to initialize Acedium chunk boundary bridge; falling back to Sodium render lists", exception);
                }
            }
            acediumAvailable = available;
            acediumChecked = true;
            return available;
        }
    }

    private void applyVisible(Object viewport) throws Throwable {
        additions.clear();
        removals.clear();
        if (positions.size() == visible.size() && containsEveryVisiblePosition()) {
            clearDepthIfEmpty(viewport);
            return;
        }
        obsolete.clear();
        var current = positions.keySet().iterator();
        while (current.hasNext()) {
            long position = current.nextLong();
            if (!visible.contains(position)) obsolete.add(position);
        }
        for (int index = 0; index < obsolete.size(); index++) {
            removePosition.invokeExact(renderer, obsolete.getLong(index));
        }
        var added = visible.iterator();
        while (added.hasNext()) {
            long position = added.nextLong();
            if (!positions.containsKey(position)) addPosition.invokeExact(renderer, position);
        }
        clearDepthIfEmpty(viewport);
    }

    private boolean containsEveryVisiblePosition() {
        var current = visible.iterator();
        while (current.hasNext()) {
            if (!positions.containsKey(current.nextLong())) return false;
        }
        return true;
    }

    private void clearDepthIfEmpty(Object viewport) throws Throwable {
        if (positions.isEmpty()) {
            if (depthBuffer == null) {
                depthBuffer = field(viewport.getClass(), "depthBoundingBuffer");
                Method method = depthBuffer.getType().getMethod("clear", float.class);
                method.trySetAccessible();
                clearBuffer = MethodHandles.lookup().unreflect(method)
                        .asType(MethodType.methodType(void.class, Object.class, float.class));
            }
            Object buffer = depthBuffer.get(viewport);
            if (buffer != null) {
                clearBuffer.invokeExact(buffer, clearDepth);
            }
        }
    }

    private static Field optionalField(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    private static Field field(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new IllegalStateException("Missing chunk boundary field " + type.getName() + "." + name);
    }
}
