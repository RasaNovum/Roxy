package net.rasanovum.roxyhost;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RoxyEmbeddiumIngest {
    private static volatile Access access;
    private static volatile Field trackerFlags;
    private static boolean warned;

    private RoxyEmbeddiumIngest() {}

    public static void reset(ClientLevel world) {
        try {
            Object renderer = renderer(world);
            if (renderer != null) {
                Object bounds = access(renderer).bounds.get(renderer);
                access(renderer).reset.invoke(bounds);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            warn(failure);
        }
    }

    public static boolean ingestChunk(ClientLevel world, int x, int z) {
        try {
            Object renderer = renderer(world);
            if (renderer == null) return false;
            Access current = access(renderer);
            if (!current.ingestEnabled.getBoolean(current.config)) return false;
            ChunkAccess chunk = world.getChunk(x, z, ChunkStatus.FULL, false);
            return chunk instanceof LevelChunk full && Boolean.TRUE.equals(current.ingestChunk.invoke(null, full));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            warn(failure);
            return false;
        }
    }

    public static boolean lightReady(ChunkTracker tracker, int x, int z) {
        try {
            Field field = trackerFlags;
            if (field == null) {
                field = ChunkTracker.class.getDeclaredField("single");
                field.setAccessible(true);
                trackerFlags = field;
            }
            Long2IntOpenHashMap flags = (Long2IntOpenHashMap) field.get(tracker);
            return (flags.getOrDefault(ChunkPos.asLong(x, z), 0) & 3) == 3;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            warn(failure);
            return false;
        }
    }

    public static void ingestSection(ClientLevel world, ChunkTracker tracker, int x, int y, int z) {
        try {
            Object renderer = renderer(world);
            if (renderer == null) return;
            Access current = access(renderer);
            if (!current.ingestEnabled.getBoolean(current.config)) return;
            if (!lightReady(tracker, x, z)) return;
            ChunkAccess chunk = world.getChunk(x, z, ChunkStatus.FULL, false);
            if (!(chunk instanceof LevelChunk full)) return;
            LevelChunkSection[] sections = full.getSections();
            int index = y - world.getMinSection();
            if (index < 0 || index >= sections.length) return;
            Object engine = current.getEngine.invoke(renderer);
            if (engine == null) return;
            SectionPos pos = SectionPos.of(x, y, z);
            DataLayer block = RoxyLegacyLightBridge.snapshot(world.getLightEngine().getLayerListener(LightLayer.BLOCK), pos);
            DataLayer sky = RoxyLegacyLightBridge.snapshot(world.getLightEngine().getLayerListener(LightLayer.SKY), pos);
            current.ingestSection.invoke(null, engine, sections[index], x, y, z,
                    block == null ? null : block.copy(), sky == null ? null : sky.copy());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            warn(failure);
        }
    }

    private static Object renderer(ClientLevel world) throws ReflectiveOperationException {
        Minecraft client = Minecraft.getInstance();
        if (world == null || client.level != world || client.levelRenderer == null) return null;
        return client.levelRenderer.getClass().getMethod("voxy$getRenderSystem").invoke(client.levelRenderer);
    }

    private static Access access(Object renderer) throws ReflectiveOperationException {
        Access current = access;
        if (current != null) return current;
        synchronized (RoxyEmbeddiumIngest.class) {
            if (access != null) return access;
            ClassLoader loader = renderer.getClass().getClassLoader();
            Class<?> configType = Class.forName("me.cortex.voxy.client.config.VoxyConfig", false, loader);
            Object config = configType.getField("CONFIG").get(null);
            Class<?> engineType = Class.forName("me.cortex.voxy.common.world.WorldEngine", false, loader);
            Class<?> service = Class.forName("me.cortex.voxy.common.world.service.VoxelIngestService", false, loader);
            Field bounds = renderer.getClass().getField("chunkBoundRenderer");
            current = new Access(config, configType.getField("ingestEnabled"), bounds,
                    bounds.getType().getMethod("reset"), renderer.getClass().getMethod("getEngine"),
                    service.getMethod("tryAutoIngestChunk", LevelChunk.class),
                    service.getMethod("rawIngest", engineType, LevelChunkSection.class, int.class, int.class, int.class,
                            DataLayer.class, DataLayer.class));
            access = current;
            return current;
        }
    }

    private static synchronized void warn(Throwable failure) {
        if (!warned) {
            warned = true;
            LoggerFactory.getLogger("Roxy").warn("Embeddium chunk ingestion or boundary reset failed", failure);
        }
    }

    private record Access(Object config, Field ingestEnabled, Field bounds, Method reset, Method getEngine,
                          Method ingestChunk, Method ingestSection) {}
}
