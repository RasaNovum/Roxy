package net.rasanovum.roxyhost;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderList;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.passes.BlockRenderPass;
import net.minecraft.core.SectionPos;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RoxyChunkBoundaryMask {
    private static Field managerField;
    private static Field renderListField;
    private final Object renderer;
    private final Long2IntOpenHashMap positions;
    private final LongOpenHashSet additions;
    private final LongOpenHashSet removals;
    private final LongOpenHashSet visible = new LongOpenHashSet();
    private final LongArrayList obsolete = new LongArrayList();
    private final Method addPosition;
    private final Method removePosition;
    private final float clearDepth;
    private Field depthBuffer;
    private Method clearBuffer;

    public RoxyChunkBoundaryMask(Object renderer) {
        this.renderer = renderer;
        try {
            Class<?> type = renderer.getClass();
            positions = (Long2IntOpenHashMap) field(type, "chunk2idx").get(renderer);
            additions = (LongOpenHashSet) field(type, "addQueue").get(renderer);
            removals = (LongOpenHashSet) field(type, "remQueue").get(renderer);
            addPosition = type.getDeclaredMethod("_addPos", long.class);
            removePosition = type.getDeclaredMethod("_remPos", long.class);
            addPosition.setAccessible(true);
            removePosition.setAccessible(true);
            Object properties = field(type, "properties").get(renderer);
            clearDepth = (float) properties.getClass().getMethod("inverseClearDepth").invoke(properties);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to initialize Voxy's visible chunk boundary", exception);
        }
    }

    public void sync(Object viewport) {
        try {
            visible.clear();
            if (managerField == null) managerField = field(SodiumWorldRenderer.class, "renderSectionManager");
            SodiumWorldRenderer sodium = SodiumWorldRenderer.instanceNullable();
            RenderSectionManager manager = sodium == null ? null : (RenderSectionManager) managerField.get(sodium);
            if (manager != null) {
                if (renderListField == null) renderListField = field(RenderSectionManager.class, "chunkRenderList");
                ChunkRenderList renderList = (ChunkRenderList) renderListField.get(manager);
                for (var entry : renderList.sorted(false)) {
                    for (var section : entry.getValue()) {
                        if (section != null && section.isBuilt() && !section.isDisposed() && hasGeometry(section)) {
                            visible.add(SectionPos.asLong(section.getChunkX(), section.getChunkY(), section.getChunkZ()));
                        }
                    }
                }
            }
            applyVisible(viewport);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to synchronize Voxy's visible chunk boundary", exception);
        }
    }

    private static boolean hasGeometry(RenderSection section) {
        for (BlockRenderPass pass : BlockRenderPass.VALUES) {
            if (section.getGraphicsState(pass) != null) return true;
        }
        return false;
    }

    private void applyVisible(Object viewport) throws ReflectiveOperationException {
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
            removePosition.invoke(renderer, obsolete.getLong(index));
        }
        var added = visible.iterator();
        while (added.hasNext()) {
            long position = added.nextLong();
            if (!positions.containsKey(position)) addPosition.invoke(renderer, position);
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

    private void clearDepthIfEmpty(Object viewport) throws ReflectiveOperationException {
        if (positions.isEmpty()) {
            if (depthBuffer == null) {
                depthBuffer = field(viewport.getClass(), "depthBoundingBuffer");
                clearBuffer = depthBuffer.getType().getMethod("clear", float.class);
            }
            clearBuffer.invoke(depthBuffer.get(viewport), clearDepth);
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

