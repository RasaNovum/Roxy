package net.rasanovum.roxyhost.tfc;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
//? if !forge {
import java.util.List;
//?}
import net.minecraft.client.Minecraft;
//? if !forge {
import net.minecraft.client.resources.model.WeightedBakedModel;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
//? if !forge {
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;
//?}
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.rasanovum.roxy.tfc.TfcCompatConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RoxyTfcAdapter {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final ThreadLocal<Object> CLIMATE = new ThreadLocal<>();
    private static final ThreadLocal<long[]> CALENDAR = new ThreadLocal<>();
    private static boolean attempted;
    private static boolean available;
    private static boolean colourProviderAttempted;
    private static boolean warned;
    private static Class<?> leafClass;
    //? if forge {
    /*private static Method leafDistance;
    *///?} else {
    private static IntegerProperty leafDistance;
    //?}
    private static BooleanProperty leafPersistent;
    //? if !forge {
    private static Class<?> modelClass;
    //?}
    private static Constructor<?> chunkConstructor;
    private static Constructor<?> layerConstructor;
    private static Method updatePacket;
    //? if !forge {
    private static Method selectModel;
    //?}
    private static Method colourProvider;
    //? if !forge {
    private static Field denseModel;
    private static Field weightedModels;
    private static Field totalModelWeight;
    //?}
    private static Method day;
    private static Method calendarTicks;
    private static Method monthDays;
    private static Object calendar;
    private static Object forest;
    private static Method capture;
    private static Field[] layers;
    private static Method[] corners;
    private static Method chunkPosition;
    private static Method climateModel;
    private static Class<?> overworldClimate;
    private static volatile boolean snapshotHookInstalled;
    private static volatile boolean calendarHookInstalled;

    private RoxyTfcAdapter() {}

    public static synchronized boolean available() {
        return available(null);
    }

    public static synchronized boolean available(ClassLoader voxyLoader) {
        if (!TfcCompatConfig.enabled()) return false;
        if (!attempted) {
            attempted = true;
            try {
                ClassLoader loader = RoxyTfcAdapter.class.getClassLoader();
                leafClass = Class.forName("net.dries007.tfc.common.blocks.wood.TFCLeavesBlock", false, loader);
                //? if forge {
                /*leafPersistent = (BooleanProperty) leafClass.getField("PERSISTENT").get(null);
                leafDistance = leafClass.getDeclaredMethod("getDistanceProperty");
                leafDistance.setAccessible(true);
                climateModel = Class.forName("net.dries007.tfc.util.climate.Climate", false, loader)
                        .getMethod("model", net.minecraft.world.level.Level.class);
                overworldClimate = Class.forName("net.dries007.tfc.util.climate.OverworldClimateModel", false, loader);
                Class<?> chunk = Class.forName("net.dries007.tfc.world.chunkdata.ChunkData", true, loader);
                Class<?> layer = Class.forName("net.dries007.tfc.world.chunkdata.LerpFloatLayer", false, loader);
                Class<?> forestClass = Class.forName("net.dries007.tfc.world.chunkdata.ForestType", false, loader);
                chunkConstructor = chunk.getConstructor(ChunkPos.class);
                layerConstructor = layer.getConstructor(float.class, float.class, float.class, float.class);
                updatePacket = chunk.getMethod("onUpdatePacket", layer, layer, forestClass, float.class, float.class);
                forest = forestClass.getEnumConstants()[0];
                Class<?> calendars = Class.forName("net.dries007.tfc.util.calendar.Calendars", true, loader);
                calendar = calendars.getField("CLIENT").get(null);
                Class<?> calendarApi = Class.forName("net.dries007.tfc.util.calendar.ICalendar", false, loader);
                day = calendarApi.getMethod("getTotalCalendarDays");
                calendarTicks = calendarApi.getMethod("getCalendarTicks");
                monthDays = calendarApi.getMethod("getCalendarDaysInMonth");
                layers = new Field[2];
                String[] names = {"rainfallLayer", "temperatureLayer"};
                for (int i = 0; i < layers.length; i++) {
                    layers[i] = chunk.getDeclaredField(names[i]);
                    layers[i].setAccessible(true);
                }
                *///?} else {
                leafDistance = (IntegerProperty) leafClass.getField("DISTANCE").get(null);
                leafPersistent = (BooleanProperty) leafClass.getField("PERSISTENT").get(null);
                climateModel = Class.forName("net.dries007.tfc.util.climate.Climate", false, loader)
                        .getMethod("get", net.minecraft.world.level.Level.class);
                overworldClimate = Class.forName("net.dries007.tfc.util.climate.OverworldClimateModel", false, loader);
                modelClass = Class.forName("net.dries007.tfc.client.model.LeavesBlockModel", false, loader);
                Class<?> chunk = Class.forName("net.dries007.tfc.world.chunkdata.ChunkData", true, loader);
                Class<?> layer = Class.forName("net.dries007.tfc.world.chunkdata.LerpFloatLayer", false, loader);
                Class<?> forestClass = Class.forName("net.dries007.tfc.world.chunkdata.ForestType", false, loader);
                chunkConstructor = chunk.getConstructor(ChunkPos.class);
                layerConstructor = layer.getConstructor(float.class, float.class, float.class, float.class);
                updatePacket = chunk.getMethod("onUpdatePacket", layer, layer, layer, layer, forestClass);
                forest = forestClass.getEnumConstants()[0];
                selectModel = modelClass.getDeclaredMethod("getModelFromBlockState", BlockState.class, BlockPos.class);
                selectModel.setAccessible(true);
                denseModel = modelClass.getDeclaredField("denseLeavesBakedModel");
                denseModel.setAccessible(true);
                weightedModels = WeightedBakedModel.class.getDeclaredField("list");
                weightedModels.setAccessible(true);
                totalModelWeight = WeightedBakedModel.class.getDeclaredField("totalWeight");
                totalModelWeight.setAccessible(true);
                Class<?> calendars = Class.forName("net.dries007.tfc.util.calendar.Calendars", true, loader);
                calendar = calendars.getField("CLIENT").get(null);
                Class<?> calendarApi = Class.forName("net.dries007.tfc.util.calendar.ICalendar", false, loader);
                day = calendarApi.getMethod("getTotalCalendarDays");
                calendarTicks = calendarApi.getMethod("getCalendarTicks");
                monthDays = calendarApi.getMethod("getCalendarDaysInMonth");
                layers = new Field[4];
                String[] names = {"rainfallLayer", "rainVarianceLayer", "baseGroundwaterLayer", "temperatureLayer"};
                for (int i = 0; i < 4; i++) {
                    layers[i] = chunk.getDeclaredField(names[i]);
                    layers[i].setAccessible(true);
                }
                //?}
                corners = new Method[]{layer.getMethod("value00"), layer.getMethod("value01"),
                        layer.getMethod("value10"), layer.getMethod("value11")};
                chunkPosition = chunk.getMethod("getPos");
                capture = Class.forName("net.rasanovum.roxy.tfc.TfcVoxyBridge", true, loader)
                        .getMethod("capture", Object.class, int.class, int.class, float[].class);
                available = true;
            } catch (ClassNotFoundException absent) {
                //? if forge {
                /*if (leafClass != null) warn(absent);
                *///?}
            } catch (ReflectiveOperationException | LinkageError failure) {
                warn(failure);
            }
        }
        if (available && voxyLoader != null && !colourProviderAttempted) {
            colourProviderAttempted = true;
            try {
                Class<?> modelFactory = Class.forName("me.cortex.voxy.client.core.model.ModelFactory", false, voxyLoader);
                colourProvider = modelFactory.getDeclaredMethod("getColourProvider", Block.class);
                colourProvider.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                colourProvider = null;
            }
        }
        return available;
    }

    public static boolean isLeaf(Object state) {
        return TfcCompatConfig.enabled() && available()
                && state instanceof BlockState blockState && leafClass.isInstance(blockState.getBlock());
    }

    public static boolean supports(Object state) {
        if (!TfcCompatConfig.enabled() || !available() || !(state instanceof BlockState blockState)
                || !blockState.getFluidState().isEmpty()) return false;
        Block block = blockState.getBlock();
        if (leafClass.isInstance(block)) return true;
        if (colourProvider == null || !"tfc".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) return false;
        try {
            return colourProvider.invoke(null, block) != null;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warn(failure);
            return false;
        }
    }

    public static Object normalize(Object state) {
        if (!isLeaf(state)) return state;
        BlockState leaf = (BlockState) state;
        BlockState defaults = leaf.getBlock().defaultBlockState();
        BlockState normalized = leaf;
        //? if forge {
        /*try {
            IntegerProperty distance = (IntegerProperty) leafDistance.invoke(leaf.getBlock());
            if (distance != null && normalized.hasProperty(distance) && defaults.hasProperty(distance)) {
                normalized = normalized.setValue(distance, defaults.getValue(distance));
            }
            if (leafPersistent != null && normalized.hasProperty(leafPersistent) && defaults.hasProperty(leafPersistent)) {
                normalized = normalized.setValue(leafPersistent, defaults.getValue(leafPersistent));
            }
            return normalized;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warn(failure);
            return leaf;
        }
        *///?} else {
        if (leafDistance != null && normalized.hasProperty(leafDistance) && defaults.hasProperty(leafDistance)) {
            normalized = normalized.setValue(leafDistance, defaults.getValue(leafDistance));
        }
        if (leafPersistent != null && normalized.hasProperty(leafPersistent) && defaults.hasProperty(leafPersistent)) {
            normalized = normalized.setValue(leafPersistent, defaults.getValue(leafPersistent));
        }
        return normalized;
        //?}
    }

    public static long calendarDay() {
        if (!TfcCompatConfig.enabled() || !available()) return Long.MIN_VALUE;
        try { return ((Number) day.invoke(calendar)).longValue(); }
        catch (ReflectiveOperationException failure) { warn(failure); return Long.MIN_VALUE; }
    }

    public static long[] calendarSnapshot() {
        if (!TfcCompatConfig.enabled() || !available()) return null;
        try { return new long[]{((Number) calendarTicks.invoke(calendar)).longValue(),
                ((Number) monthDays.invoke(calendar)).longValue()}; }
        catch (ReflectiveOperationException failure) { warn(failure); return null; }
    }

    public static Object clientLevel() { return Minecraft.getInstance().level; }

    public static boolean isOverworldClimate(Object level) {
        if (level == null || !available() || climateModel == null || overworldClimate == null) return false;
        try {
            Object model = climateModel.invoke(null, level);
            return overworldClimate.isInstance(model);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            return false;
        }
    }

    public static void requestClimate(Object level, int x, int z) {
        if (TfcCompatConfig.enabled()) RoxyTfcBackfill.request(level, x, z);
    }
    public static void tickClimate() {
        if (TfcCompatConfig.enabled()) {
            RoxyTfcBackfill.tick();
            Object level = clientLevel();
            long[] time = isOverworldClimate(level) ? calendarSnapshot() : null;
            if (time != null) RoxyTfcTerrainRefresh.tick(level, time[0], time[1]);
            else RoxyTfcTerrainRefresh.reset();
        } else {
            RoxyTfcBackfill.disable();
            RoxyTfcTerrainRefresh.disable();
        }
    }
    public static int pendingClimate() {
        return TfcCompatConfig.enabled() ? RoxyTfcBackfill.pendingCount() : 0;
    }

    public static int[] cameraChunk() {
        var position = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return new int[]{net.minecraft.util.Mth.floor(position.x) >> 4, net.minecraft.util.Mth.floor(position.z) >> 4};
    }

    public static Object[] evaluate(Object state, int x, int y, int z, Object climateSnapshot, Object calendarSnapshot) {
        if (!supports(state)) return null;
        boolean leaf = isLeaf(state);
        long[] time = calendarSnapshot instanceof long[] values && values.length == 2
                && values[1] > 0 && values[1] <= Integer.MAX_VALUE ? values : null;
        float[] snapshot = snapshotHookInstalled && calendarHookInstalled && time != null
                && climateSnapshot instanceof float[] values && values.length == 16 ? values : null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.isSameThread()) return null;
        BlockState blockState = (BlockState) state;
        Object sourceModel = minecraft.getBlockRenderer().getBlockModel(blockState);
        if (sourceModel == null) return null;
        Object previous = CLIMATE.get();
        long[] previousCalendar = CALENDAR.get();
        try {
            //? if forge {
            /*if (snapshot != null && climateModel.invoke(null, minecraft.level).getClass() != overworldClimate) snapshot = null;
            if (snapshot == null) {
                Object selected = sourceModel;
                int tint0 = minecraft.getBlockColors().getColor(blockState, null, null, 0);
                int tint1 = leaf ? -1 : minecraft.getBlockColors().getColor(blockState, null, null, 1);
                return selected == null ? null : new Object[]{selected, tint0, tint1};
            }
            Object chunk = chunkConstructor.newInstance(new ChunkPos(x >> 4, z >> 4));
            CLIMATE.set(chunk);
            CALENDAR.set(time);
            Object rainfall = layerConstructor.newInstance(snapshot[0], snapshot[1], snapshot[2], snapshot[3]);
            Object temperature = layerConstructor.newInstance(snapshot[12], snapshot[13], snapshot[14], snapshot[15]);
            updatePacket.invoke(chunk, rainfall, temperature, forest, 0.0f, 0.0f);
            BlockPos position = new BlockPos(x, y, z);
            Object selected = sourceModel;
            int tint0 = minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 0);
            int tint1 = leaf ? -1 : minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 1);
            return new Object[]{selected, tint0, tint1};
            *///?} else {
            Object leafModel = leaf ? representativeLeafModel(sourceModel) : null;
            if (snapshot != null && climateModel.invoke(null, minecraft.level).getClass() != overworldClimate) snapshot = null;
            if (snapshot == null) {
                Object selected = leafModel == null ? sourceModel : denseModel.get(leafModel);
                int tint0 = minecraft.getBlockColors().getColor(blockState, null, null, 0);
                int tint1 = leaf ? -1 : minecraft.getBlockColors().getColor(blockState, null, null, 1);
                return selected == null ? null : new Object[]{selected, tint0, tint1};
            }
            Object chunk = chunkConstructor.newInstance(new ChunkPos(x >> 4, z >> 4));
            CLIMATE.set(chunk);
            CALENDAR.set(time);
            Object[] values = new Object[5];
            for (int i = 0; i < 4; i++) {
                int offset = i * 4;
                values[i] = layerConstructor.newInstance(snapshot[offset], snapshot[offset + 1],
                        snapshot[offset + 2], snapshot[offset + 3]);
            }
            values[4] = forest;
            updatePacket.invoke(chunk, values);
            BlockPos position = new BlockPos(x, y, z);
            Object selected = leafModel == null ? sourceModel : selectModel.invoke(leafModel, blockState, position);
            int tint0 = minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 0);
            int tint1 = leaf ? -1 : minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 1);
            return new Object[]{selected, tint0, tint1};
            //?}
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warn(failure);
            return null;
        } finally {
            if (previous == null) CLIMATE.remove(); else CLIMATE.set(previous);
            if (previousCalendar == null) CALENDAR.remove(); else CALENDAR.set(previousCalendar);
        }
    }

    //? if !forge {
    private static Object representativeLeafModel(Object model) throws IllegalAccessException {
        if (model instanceof WeightedBakedModel) {
            RandomSource random = RandomSource.create(42L);
            while (model instanceof WeightedBakedModel weighted) {
                int totalWeight = totalModelWeight.getInt(weighted);
                if (totalWeight <= 0) return null;
                @SuppressWarnings("unchecked")
                List<WeightedEntry.Wrapper<?>> models = (List<WeightedEntry.Wrapper<?>>) weightedModels.get(weighted);
                //? if >=1.21.1 {
                model = WeightedRandom.getWeightedItem(models, Math.abs((int) random.nextLong()) % totalWeight)
                        .map(WeightedEntry.Wrapper::data).orElse(null);
                //?} else {
                /*model = WeightedRandom.getWeightedItem(models, Math.abs((int) random.nextLong()) % totalWeight)
                        .map(WeightedEntry.Wrapper::getData).orElse(null);
                *///?}
            }
        }
        return modelClass.isInstance(model) ? model : null;
    }
    //?}

    public static Object scopedClimate() {
        Object value = CLIMATE.get();
        return value != null && TfcCompatConfig.enabled() ? value : null;
    }

    public static void snapshotHookInstalled() { snapshotHookInstalled = true; }

    public static long[] scopedCalendar() {
        long[] value = CALENDAR.get();
        return value != null && TfcCompatConfig.enabled() ? value : null;
    }

    public static void calendarHookInstalled() { calendarHookInstalled = true; }

    public static void capture(Object data) {
        if (!TfcCompatConfig.enabled() || CLIMATE.get() != null || !available()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.isSameThread()) return;
        try {
            float[] snapshot = new float[16];
            //? if forge {
            /*for (int i = 0; i < layers.length; i++) {
                Object layer = layers[i].get(data);
                if (layer == null) return;
                for (int j = 0; j < 4; j++) {
                    float value = ((Number) corners[j].invoke(layer)).floatValue();
                    if (!Float.isFinite(value)) return;
                    snapshot[(i == 0 ? 0 : 12) + j] = value;
                }
            }
            *///?} else {
            for (int i = 0; i < 4; i++) {
                Object layer = layers[i].get(data);
                if (layer == null) return;
                for (int j = 0; j < 4; j++) {
                    float value = ((Number) corners[j].invoke(layer)).floatValue();
                    if (!Float.isFinite(value)) return;
                    snapshot[i * 4 + j] = value;
                }
            }
            //?}
            ChunkPos position = (ChunkPos) chunkPosition.invoke(data);
            capture.invoke(null, minecraft.level, position.x, position.z, snapshot);
        } catch (ReflectiveOperationException | RuntimeException failure) { warn(failure); }
    }

    private static void warn(Throwable failure) {
        if (!warned) {
            warned = true;
            LOGGER.warn("TFC seasonal LoD adapter could not use the installed API; keeping existing appearances", failure);
        }
    }
}
