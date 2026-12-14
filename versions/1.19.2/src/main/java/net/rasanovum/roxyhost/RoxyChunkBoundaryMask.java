package net.rasanovum.roxyhost;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderList;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import me.jellysquid.mods.sodium.client.render.chunk.passes.BlockRenderPass;
import net.minecraft.core.SectionPos;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RoxyChunkBoundaryMask {
    private static volatile Field managerField;
    private static volatile Field renderListField;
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
            visible.clear();
            Field field = managerField;
            if (field == null) {
                field = field(SodiumWorldRenderer.class, "renderSectionManager");
                managerField = field;
            }
            SodiumWorldRenderer sodium = SodiumWorldRenderer.instanceNullable();
            RenderSectionManager manager = sodium == null ? null : (RenderSectionManager) field.get(sodium);
            if (manager != null) {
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
            }
            applyVisible(viewport);
        } catch (Error error) {
            throw error;
        } catch (Throwable throwable) {
            throw new IllegalStateException("Unable to synchronize Voxy's visible chunk boundary", throwable);
        }
    }

    private static boolean hasGeometry(RenderSection section) {
        for (BlockRenderPass pass : BlockRenderPass.VALUES) {
            if (section.getGraphicsState(pass) != null) return true;
        }
        return false;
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
