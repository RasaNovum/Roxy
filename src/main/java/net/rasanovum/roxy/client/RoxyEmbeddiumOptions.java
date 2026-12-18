package net.rasanovum.roxy.client;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.rasanovum.roxy.fog.RoxyFogConfig;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
//? if <=1.19.2 {
/*import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.control.Control;
*///?} else {
import net.minecraft.resources.ResourceLocation;
import net.rasanovum.rosetta.util.RegistryCompat;
import net.rasanovum.roxy.compat.RoxyFogModCompat;
import net.rasanovum.roxy.fog.RoxyVoxyFogPatch;
import net.rasanovum.roxy.tfc.TfcCompatConfig;
import org.embeddedt.embeddium.api.OptionGUIConstructionEvent;
import org.embeddedt.embeddium.client.gui.options.OptionIdentifier;
//?}

public final class RoxyEmbeddiumOptions {
    //? if >=1.20.1 {
    private static final ResourceLocation PAGE_ID = RegistryCompat.getLocation("roxy", "options");
    private static boolean registered;
    //?}

    private RoxyEmbeddiumOptions() {}

    //? if <=1.19.2 {
    /*public static Screen createScreen(Screen parent) {
        var screen = new me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI(parent);
        ((RoxyEmbeddiumOptionsScreen) screen).roxy$selectOptionsPage();
        return screen;
    }

    public static OptionPage createPage() {
        VoxyStorage storage = VoxyStorage.create();
        if (storage == null) return null;
        OptionGroup.Builder group = OptionGroup.createBuilder();
        OptionImpl<VoxyData, Boolean> voxyEnabled = bool(storage, "enabled", "Voxy");
        OptionImpl<VoxyData, Boolean> renderingEnabled = bool(storage, "enableRendering", "LOD rendering");
        group.add(voxyEnabled);
        group.add(renderingEnabled);
        group.add(bool(storage, "ingestEnabled", "Record loaded chunks"));
        group.add(integer(storage, "serviceThreads", "Worker threads", 1,
                Math.max(1, Runtime.getRuntime().availableProcessors()), 1));
        group.add(integer(storage, "subDivisionSize", "LOD subdivision size", 28, 256, 1));
        group.add(distance(storage));
        group.add(bool(storage, "dontUseSodiumBuilderThreads", "Separate builder threads"));
        group.add(enumOption(storage));
        return new OptionPage(Component.literal("Roxy"), ImmutableList.of(group.build(),
                fogGroup(new FogStorage(), storage, voxyEnabled, renderingEnabled)));
    }

    private static OptionGroup fogGroup(FogStorage storage, VoxyStorage voxy,
            OptionImpl<VoxyData, Boolean> voxyEnabled, OptionImpl<VoxyData, Boolean> renderingEnabled) {
        OptionGroup.Builder group = OptionGroup.createBuilder();
        OptionImpl<FogData, Boolean> enabled = OptionImpl.createBuilder(Boolean.class, storage)
                .setName(Component.translatable("roxy.fog.enabled"))
                .setTooltip(Component.translatable("roxy.fog.enabled.tooltip"))
                .setBinding((data, value) -> data.enabled = value, data -> data.enabled)
                .setControl(TickBoxControl::new)
                .build();
        storage.enabledOption = enabled;
        Option<Boolean> enabledOption = dynamic(enabled,
                () -> fogAvailable(voxy, voxyEnabled, renderingEnabled), TickBoxControl::new);
        group.add(enabledOption);
        group.add(fogRange(storage, "start", "roxy.fog.start", 0, 2047,
                () -> fogAvailable(voxy, voxyEnabled, renderingEnabled) && enabledOption.getValue()));
        group.add(fogRange(storage, "end", "roxy.fog.end", 1, 2048,
                () -> fogAvailable(voxy, voxyEnabled, renderingEnabled) && enabledOption.getValue()));
        OptionImpl<FogData, Boolean> dense = OptionImpl.createBuilder(Boolean.class, storage)
                .setName(Component.translatable("roxy.fog.dimension_dense_fog"))
                .setTooltip(Component.translatable("roxy.fog.dimension_dense_fog.tooltip"))
                .setBinding((data, value) -> data.dimensionDenseFog = value, data -> data.dimensionDenseFog)
                .setControl(TickBoxControl::new)
                .build();
        storage.denseOption = dense;
        group.add(dynamic(dense,
                () -> fogAvailable(voxy, voxyEnabled, renderingEnabled) && enabledOption.getValue(),
                TickBoxControl::new));
        return group.build();
    }

    private static Option<Integer> fogRange(FogStorage storage, String field, String key,
            int min, int max, java.util.function.BooleanSupplier enabled) {
        OptionImpl<FogData, Integer> option = OptionImpl.createBuilder(Integer.class, storage)
                .setName(Component.translatable(key))
                .setTooltip(Component.translatable(key + ".tooltip"))
                .setBinding((data, value) -> {
                    if (field.equals("start")) data.startChunks = value;
                    else data.endChunks = value;
                }, data -> field.equals("start") ? data.startChunks : data.endChunks)
                .setControl(value -> new SliderControl(value, min, max, 1,
                        ControlValueFormatter.translateVariable("roxy.fog.chunks")))
                .build();
        if (field.equals("start")) storage.startOption = option;
        else storage.endOption = option;
        return dynamic(option, enabled, value -> new SliderControl(value, min, max, 1,
                ControlValueFormatter.translateVariable("roxy.fog.chunks")));
    }

    private static <T> Option<T> dynamic(OptionImpl<FogData, T> option,
            java.util.function.BooleanSupplier enabled, java.util.function.Function<Option<T>, Control<T>> control) {
        return new Option<T>() {
            private final Control<T> backingControl = control.apply(this);
            @Override public Component getName() { return option.getName(); }
            @Override public Component getTooltip() { return option.getTooltip(); }
            @Override public OptionImpact getImpact() { return option.getImpact(); }
            @Override public Control<T> getControl() { return backingControl; }
            @Override public T getValue() { return option.getValue(); }
            @Override public void setValue(T value) { option.setValue(value); }
            @Override public void reset() { option.reset(); }
            @Override public OptionStorage<?> getStorage() { return option.getStorage(); }
            @Override public boolean isAvailable() { return enabled.getAsBoolean(); }
            @Override public boolean hasChanged() { return option.hasChanged(); }
            @Override public void applyChanges() { option.applyChanges(); }
            @Override public java.util.Collection<OptionFlag> getFlags() { return option.getFlags(); }
        };
    }

    private static boolean fogAvailable(VoxyStorage voxy, OptionImpl<VoxyData, Boolean> voxyEnabled,
            OptionImpl<VoxyData, Boolean> renderingEnabled) {
        return voxy.isFogRenderingEnabled() && voxyEnabled.getValue() && renderingEnabled.getValue() && !shadersActive();
    }

    private static OptionImpl<VoxyData, Boolean> bool(VoxyStorage storage, String key, String label) {
        var option = OptionImpl.createBuilder(Boolean.class, storage)
                .setName(Component.literal(label))
                .setTooltip(Component.literal(label))
                .setBinding((data, value) -> data.set(key, value), data -> (Boolean) data.get(key))
                .setControl(TickBoxControl::new);
        return option.build();
    }

    private static OptionImpl<VoxyData, Integer> integer(VoxyStorage storage, String key, String label,
            int min, int max, int step) {
        var option = OptionImpl.createBuilder(Integer.class, storage)
                .setName(Component.literal(label))
                .setTooltip(Component.literal(label))
                .setBinding((data, value) -> {
                            if (key.equals("subDivisionSize")) data.set(key, Float.valueOf(value.floatValue()));
                            else data.set(key, value);
                        },
                        data -> clampSlider(((Number) data.get(key)).intValue(), min, max, step))
                .setControl(value -> new SliderControl(value, min, max, step, ControlValueFormatter.number()));
        return option.build();
    }

    private static OptionImpl<VoxyData, Integer> distance(VoxyStorage storage) {
        var option = OptionImpl.createBuilder(Integer.class, storage)
                .setName(Component.literal("Render distance (chunks)"))
                .setTooltip(Component.literal("Render distance in chunks"))
                .setBinding((data, value) -> data.set("sectionRenderDistance", value / 32.0F),
                        data -> clampSlider(Math.round(((Number) data.get("sectionRenderDistance")).floatValue() * 32), 20, 2048, 2))
                .setControl(value -> new SliderControl(value, 20, 2048, 2, ControlValueFormatter.number()));
        return option.build();
    }

    private static OptionImpl<VoxyData, SsaoMode> enumOption(VoxyStorage storage) {
        var option = OptionImpl.createBuilder(SsaoMode.class, storage)
                .setName(Component.literal("Ambient occlusion"))
                .setTooltip(Component.literal("Ambient occlusion mode used by Voxy"))
                .setBinding((data, value) -> data.set("ssaoMode", value.name()),
                        data -> SsaoMode.from((String) data.get("ssaoMode")))
                .setControl(value -> new CyclingControl<>(value, SsaoMode.class));
        return option.build();
    }
    *///?} else {
    public static synchronized void register() {
        if (registered) return;
        registered = true;
        OptionGUIConstructionEvent.BUS.addListener(RoxyEmbeddiumOptions::onOptionsConstructed);
    }

    private static void onOptionsConstructed(OptionGUIConstructionEvent event) {
        event.addPage(createPage());
    }

    public static Screen createScreen(Screen parent) {
        return new org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen(parent, List.of(createPage()));
    }

    private static OptionPage createPage() {
        List<OptionGroup> groups = new ArrayList<>();
        VoxyStorage voxyStorage = VoxyStorage.create();
        if (voxyStorage != null) groups.add(voxyGroup(voxyStorage));
        if (RoxyFogModCompat.supportedModPresent()) {
            groups.add(fogGroup(new FogStorage(), voxyStorage != null));
        } else {
            groups.add(terrainFogGroup(new TerrainFogStorage(), voxyStorage));
        }
        if (TfcCompatConfig.installed()) groups.add(tfcGroup(new TfcStorage()));
        return new OptionPage(OptionIdentifier.create(PAGE_ID), Component.literal("Roxy"), ImmutableList.copyOf(groups));
    }

    private static OptionGroup voxyGroup(VoxyStorage storage) {
        OptionGroup.Builder group = OptionGroup.createBuilder();
        OptionImpl<VoxyData, Boolean> enabled = bool(storage, "enabled", "Voxy");
        OptionImpl<VoxyData, Boolean> rendering = bool(storage, "enableRendering", "LOD rendering");
        storage.setFogOptions(enabled, rendering);
        group.add(enabled);
        group.add(rendering);
        group.add(bool(storage, "ingestEnabled", "Record loaded chunks"));
        group.add(integer(storage, "serviceThreads", "Worker threads", 1,
                Math.max(1, Runtime.getRuntime().availableProcessors()), 1));
        group.add(integer(storage, "subDivisionSize", "LOD subdivision size", 28, 256, 1));
        group.add(distance(storage));
        group.add(bool(storage, "dontUseSodiumBuilderThreads", "Separate builder threads"));
        group.add(enumOption(storage, "ssaoMode", "Ambient occlusion"));
        return group.build();
    }

    private static OptionImpl<VoxyData, Integer> integer(VoxyStorage storage, String key, String label,
            int min, int max, int step) {
        var option = OptionImpl.createBuilder(Integer.class, storage)
                .setId(id(key, Integer.class))
                .setName(Component.literal(label))
                .setTooltip(Component.literal(label))
                .setBinding((data, value) -> {
                            if (key.equals("subDivisionSize")) data.set(key, Float.valueOf(value.floatValue()));
                            else data.set(key, value);
                        },
                        data -> clampSlider(((Number) data.get(key)).intValue(), min, max, step))
                .setControl(value -> new SliderControl(value, min, max, step, ControlValueFormatter.number()));
        return option.build();
    }

    private static OptionImpl<VoxyData, Integer> distance(VoxyStorage storage) {
        var option = OptionImpl.createBuilder(Integer.class, storage)
                .setId(id("sectionRenderDistance", Integer.class))
                .setName(Component.literal("Render distance (chunks)"))
                .setTooltip(Component.literal("Render distance in chunks"))
                .setBinding((data, value) -> data.set("sectionRenderDistance", value / 32.0F),
                        data -> clampSlider(Math.round(((Number) data.get("sectionRenderDistance")).floatValue() * 32), 20, 2048, 2))
                .setControl(value -> new SliderControl(value, 20, 2048, 2, ControlValueFormatter.number()));
        return option.build();
    }

    private static OptionGroup fogGroup(FogStorage storage, boolean voxyAvailable) {
        OptionGroup.Builder group = OptionGroup.createBuilder();
        var automatic = booleanOption("fog_automatic", "roxy.fog.automatic", fogTooltip("automatic.tooltip"), storage,
                (data, value) -> data.automatic = value, data -> data.automatic,
                () -> fogAvailable(voxyAvailable));
        group.add(automatic);
        group.add(integerOption("fog_start", "roxy.fog.start", fogTooltip("start.tooltip"), storage, 0, 511, 1,
                ControlValueFormatter.translateVariable("roxy.fog.chunks"),
                (data, value) -> data.startChunks = value, data -> data.startChunks,
                () -> fogAvailable(voxyAvailable)));
        group.add(integerOption("weather_fog_roll_in", "roxy.fog.weather_roll_in", fogTooltip("weather_roll_in.tooltip"), storage,
                0, 100, 1, ControlValueFormatter.percentage(),
                (data, value) -> data.weatherRollIn = value, data -> data.weatherRollIn,
                () -> fogAvailable(voxyAvailable) && automatic.getValue()));
        group.add(booleanOption("dimension_dense_fog", "roxy.fog.dimension_dense_fog",
                Component.translatable("roxy.fog.dimension_dense_fog.tooltip"), storage,
                (data, value) -> data.dimensionDenseFog = value, data -> data.dimensionDenseFog,
                () -> fogAvailable(voxyAvailable)));
        return group.build();
    }

    private static OptionGroup terrainFogGroup(TerrainFogStorage storage, VoxyStorage voxyStorage) {
        OptionGroup.Builder group = OptionGroup.createBuilder();
        var enabled = booleanOption("terrain_fog_enabled", "roxy.terrain_fog.enabled",
                Component.translatable("roxy.terrain_fog.enabled.tooltip"), storage,
                (data, value) -> data.enabled = value, data -> data.enabled,
                () -> terrainFogAvailable(voxyStorage));
        group.add(enabled);
        var start = integerOption("terrain_fog_start", "roxy.terrain_fog.start",
                Component.translatable("roxy.terrain_fog.start.tooltip"), storage, 0, 2047, 1,
                ControlValueFormatter.translateVariable("roxy.terrain_fog.chunks"),
                (data, value) -> data.startChunks = value, data -> data.startChunks,
                () -> terrainFogAvailable(voxyStorage) && enabled.getValue());
        group.add(start);
        var end = integerOption("terrain_fog_end", "roxy.terrain_fog.end",
                Component.translatable("roxy.terrain_fog.end.tooltip"), storage, 1, 2048, 1,
                ControlValueFormatter.translateVariable("roxy.terrain_fog.chunks"),
                (data, value) -> data.endChunks = value, data -> data.endChunks,
                () -> terrainFogAvailable(voxyStorage) && enabled.getValue());
        group.add(end);
        var dense = booleanOption("dimension_dense_fog", "roxy.fog.dimension_dense_fog",
                Component.translatable("roxy.fog.dimension_dense_fog.tooltip"), storage,
                (data, value) -> data.dimensionDenseFog = value, data -> data.dimensionDenseFog,
                () -> terrainFogAvailable(voxyStorage) && enabled.getValue());
        group.add(dense);
        storage.setOptions(enabled, start, end, dense);
        return group.build();
    }

    private static boolean terrainFogAvailable(VoxyStorage voxyStorage) {
        return !RoxyFogModCompat.supportedModPresent() && !shadersActive()
                && RoxyVoxyFogPatch.optionsEnabled()
                && voxyStorage != null && voxyStorage.isFogRenderingEnabled();
    }

    private static Component fogTooltip(String key) {
        Component description = Component.translatable("roxy.fog." + key);
        return RoxyFogModCompat.supportedModPresent() ? description
                : Component.translatable("roxy.fog.requires_mod").copy().append("\n\n").append(description);
    }

    private static OptionGroup tfcGroup(TfcStorage storage) {
        OptionGroup.Builder group = OptionGroup.createBuilder();
        var enabled = booleanOption("tfc_day_cycle_lod_updates", "roxy.tfc.day_cycle", Component.translatable("roxy.tfc.day_cycle.tooltip"), storage,
                (data, value) -> data.enabled = value, data -> data.enabled,
                TfcCompatConfig::installed);
        group.add(enabled);
        group.add(booleanOption("tfc_show_progress", "roxy.tfc.show_progress", Component.translatable("roxy.tfc.show_progress.tooltip"), storage,
                (data, value) -> data.showProgress = value, data -> data.showProgress,
                () -> TfcCompatConfig.installed() && enabled.getValue()));
        return group.build();
    }

    private static OptionImpl<VoxyData, Boolean> bool(VoxyStorage storage, String key, String label) {
        return booleanOption(key, "roxy.embeddium." + key, Component.translatable("roxy.embeddium." + key + ".tooltip"), storage,
                (data, value) -> data.setBoolean(key, value), data -> data.getBoolean(key), () -> true, label);
    }

    private static <S> OptionImpl<S, Boolean> booleanOption(String key, String label, Component tooltip,
            OptionStorage<S> storage, java.util.function.BiConsumer<S, Boolean> setter,
            java.util.function.Function<S, Boolean> getter, java.util.function.BooleanSupplier enabled) {
        return booleanOption(key, label, tooltip, storage, setter, getter, enabled, null);
    }

    private static <S> OptionImpl<S, Boolean> booleanOption(String key, String label, Component tooltip,
            OptionStorage<S> storage, java.util.function.BiConsumer<S, Boolean> setter,
            java.util.function.Function<S, Boolean> getter, java.util.function.BooleanSupplier enabled,
            String literalLabel) {
        var option = OptionImpl.createBuilder(Boolean.class, storage)
                .setId(id(key, Boolean.class))
                .setName(literalLabel == null ? Component.translatable(label) : Component.literal(literalLabel))
                .setTooltip(tooltip)
                .setBinding(setter, getter)
                .setControl(TickBoxControl::new)
                .setEnabledPredicate(enabled);
        return option.build();
    }

    private static <S> OptionImpl<S, Integer> integerOption(String key, String label, Component tooltip,
            OptionStorage<S> storage, int min, int max, int step, ControlValueFormatter formatter,
            java.util.function.BiConsumer<S, Integer> setter, java.util.function.Function<S, Integer> getter,
            java.util.function.BooleanSupplier enabled) {
        var option = OptionImpl.createBuilder(Integer.class, storage)
                .setId(id(key, Integer.class))
                .setName(Component.translatable(label))
                .setTooltip(tooltip)
                .setBinding(setter, getter)
                .setControl(value -> new SliderControl(value, min, max, step, formatter))
                .setEnabledPredicate(enabled);
        return option.build();
    }

    private static OptionImpl<VoxyData, SsaoMode> enumOption(VoxyStorage storage, String key, String label) {
        var option = OptionImpl.createBuilder(SsaoMode.class, storage)
                .setId(id(key, SsaoMode.class))
                .setName(Component.literal(label))
                .setTooltip(Component.literal(label))
                .setBinding((data, value) -> data.set(key, value.name()), data -> SsaoMode.from((String) data.get(key)))
                .setControl(value -> new CyclingControl<>(value, SsaoMode.class))
                .setEnabledPredicate(() -> true);
        return option.build();
    }

    private static <T> OptionIdentifier<T> id(String path, Class<T> type) {
        return OptionIdentifier.create(RegistryCompat.getLocation("roxy", path), type);
    }

    private static boolean fogAvailable(boolean voxyAvailable) {
        if (!RoxyFogModCompat.supportedModPresent() || shadersActive()) return false;
        return RoxyVoxyFogPatch.optionsEnabled() && (!voxyAvailable || VoxyStorage.enabledForFog());
    }
    //?}

    private static int clampSlider(int value, int min, int max, int step) {
        int clamped = Math.max(min, Math.min(max, value));
        return step <= 1 ? clamped : min + ((clamped - min) / step) * step;
    }

    private static boolean shadersActive() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", false,
                    RoxyEmbeddiumOptions.class.getClassLoader());
            Object instance = api.getMethod("getInstance").invoke(null);
            return Boolean.TRUE.equals(api.getMethod("isShaderPackInUse").invoke(instance));
        } catch (ClassNotFoundException exception) {
            return false;
        } catch (ReflectiveOperationException | LinkageError exception) {
            return true;
        }
    }

    private enum SsaoMode {
        AUTO, BASIC, BETTER, BEST;

        private static SsaoMode from(String value) {
            try {
                return valueOf(value);
            } catch (IllegalArgumentException | NullPointerException exception) {
                return AUTO;
            }
        }
    }

    private static final class VoxyData {
        private final Map<String, Object> values;
        private VoxyData(Map<String, Object> values) { this.values = values; }
        private Object get(String key) { return values.get(key); }
        private void set(String key, Object value) { values.put(key, value); }
        private boolean getBoolean(String key) { return (boolean) values.get(key); }
        private void setBoolean(String key, boolean value) { values.put(key, value); }
    }

    private static final class VoxyStorage implements OptionStorage<VoxyData> {
        private final Object config;
        private final Map<String, Object> initial = new LinkedHashMap<>();
        private final Map<String, Object> values = new LinkedHashMap<>();
        //? if >=1.20.1 {
        private OptionImpl<VoxyData, Boolean> enabledOption;
        private OptionImpl<VoxyData, Boolean> renderingOption;
        //?}
        private final List<String> fields = List.of("enabled", "enableRendering", "ingestEnabled", "sectionRenderDistance",
                "serviceThreads", "subDivisionSize", "dontUseSodiumBuilderThreads", "ssaoMode");

        private VoxyStorage(Object config) throws ReflectiveOperationException {
            this.config = config;
            for (String field : fields) {
                Object value = config.getClass().getField(field).get(config);
                initial.put(field, value);
                values.put(field, value);
            }
        }

        private static VoxyStorage create() {
            try {
                Class<?> type = Class.forName("me.cortex.voxy.client.config.VoxyConfig", false,
                        RoxyEmbeddiumOptions.class.getClassLoader());
                return new VoxyStorage(type.getField("CONFIG").get(null));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                return null;
            }
        }

        //? if >=1.20.1 {
        private static boolean enabledForFog() {
            try {
                Class<?> configType = Class.forName("me.cortex.voxy.client.config.VoxyConfig", false,
                        RoxyEmbeddiumOptions.class.getClassLoader());
                Object config = configType.getField("CONFIG").get(null);
                if (!configType.getField("enabled").getBoolean(config)) return false;
                Class<?> common = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false,
                        RoxyEmbeddiumOptions.class.getClassLoader());
                return Boolean.TRUE.equals(common.getMethod("isAvailable").invoke(null));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                return false;
            }
        }

        private void setFogOptions(OptionImpl<VoxyData, Boolean> enabled,
                OptionImpl<VoxyData, Boolean> rendering) {
            enabledOption = enabled;
            renderingOption = rendering;
        }

        private boolean isFogRenderingEnabled() {
            return enabledOption != null && renderingOption != null
                    && Boolean.TRUE.equals(enabledOption.getValue()) && Boolean.TRUE.equals(renderingOption.getValue());
        }
        //?} else {
        /*private boolean isFogRenderingEnabled() {
            return Boolean.TRUE.equals(values.get("enabled")) && Boolean.TRUE.equals(values.get("enableRendering"));
        }
        *///?}

        @Override
        public VoxyData getData() {
            return new VoxyData(values);
        }

        @Override
        public void save() {
            try {
                Set<String> modified = new java.util.HashSet<>();
                for (String name : fields) {
                    Object value = values.get(name);
                    if (!java.util.Objects.equals(initial.get(name), value)) {
                        config.getClass().getField(name).set(config, value);
                        modified.add(name);
                    }
                }
                if (!modified.isEmpty()) {
                    config.getClass().getMethod("save").invoke(config);
                    RoxyVoxyOptions.applyChanges(config, modified);
                    initial.clear();
                    initial.putAll(values);
                }
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to apply Voxy settings", exception);
            }
        }
    }

    //? if <=1.19.2 {
    /*private static final class FogStorage implements OptionStorage<FogData> {
        private final FogData data = new FogData(RoxyFogConfig.get());
        private OptionImpl<FogData, Boolean> enabledOption;
        private OptionImpl<FogData, Integer> startOption;
        private OptionImpl<FogData, Integer> endOption;
        private OptionImpl<FogData, Boolean> denseOption;

        @Override public FogData getData() { return data; }

        @Override
        public void save() {
            RoxyFogConfig.Settings settings = RoxyFogConfig.get();
            settings.enabled = data.enabled;
            settings.start = data.startChunks * 16;
            settings.end = data.endChunks * 16;
            settings.dimensionDenseFog = data.dimensionDenseFog;
            settings.normalize();
            data.set(settings);
            RoxyFogConfig.save();
            if (enabledOption != null) enabledOption.reset();
            if (startOption != null) startOption.reset();
            if (endOption != null) endOption.reset();
            if (denseOption != null) denseOption.reset();
        }
    }

    private static final class FogData {
        private boolean enabled;
        private int startChunks;
        private int endChunks;
        private boolean dimensionDenseFog;

        private FogData(RoxyFogConfig.Settings settings) { set(settings); }

        private void set(RoxyFogConfig.Settings settings) {
            enabled = settings.enabled;
            startChunks = settings.start / 16;
            endChunks = settings.end / 16;
            dimensionDenseFog = settings.dimensionDenseFog;
        }
    }
    *///?} else {
    private static final class FogStorage implements OptionStorage<FogData> {
        private final FogData data = new FogData(RoxyFogConfig.get());
        @Override public FogData getData() { return data; }
        @Override public void save() {
            RoxyFogConfig.Settings settings = RoxyFogConfig.get();
            settings.automatic = data.automatic;
            settings.start = data.startChunks * 16;
            settings.weatherRollIn = data.weatherRollIn;
            settings.dimensionDenseFog = data.dimensionDenseFog;
            RoxyFogConfig.save();
        }
    }

    private static final class TerrainFogStorage implements OptionStorage<TerrainFogData> {
        private final TerrainFogData data = new TerrainFogData(RoxyFogConfig.get());
        private OptionImpl<TerrainFogData, Boolean> enabledOption;
        private OptionImpl<TerrainFogData, Integer> startOption;
        private OptionImpl<TerrainFogData, Integer> endOption;
        private OptionImpl<TerrainFogData, Boolean> denseOption;

        @Override public TerrainFogData getData() { return data; }

        private void setOptions(OptionImpl<TerrainFogData, Boolean> enabled,
                OptionImpl<TerrainFogData, Integer> start, OptionImpl<TerrainFogData, Integer> end,
                OptionImpl<TerrainFogData, Boolean> dense) {
            enabledOption = enabled;
            startOption = start;
            endOption = end;
            denseOption = dense;
        }

        @Override public void save() {
            RoxyFogConfig.Settings settings = RoxyFogConfig.get();
            settings.terrainEnabled = data.enabled;
            settings.terrainStart = data.startChunks * 16;
            settings.terrainEnd = data.endChunks * 16;
            settings.dimensionDenseFog = data.dimensionDenseFog;
            settings.normalize();
            data.set(settings);
            RoxyFogConfig.save();
            if (enabledOption != null) enabledOption.reset();
            if (startOption != null) startOption.reset();
            if (endOption != null) endOption.reset();
            if (denseOption != null) denseOption.reset();
        }
    }

    private static final class TerrainFogData {
        private boolean enabled;
        private int startChunks;
        private int endChunks;
        private boolean dimensionDenseFog;

        private TerrainFogData(RoxyFogConfig.Settings settings) { set(settings); }

        private void set(RoxyFogConfig.Settings settings) {
            enabled = settings.terrainEnabled;
            startChunks = settings.terrainStart / 16;
            endChunks = settings.terrainEnd / 16;
            dimensionDenseFog = settings.dimensionDenseFog;
        }
    }

    private static final class FogData {
        private boolean automatic;
        private int startChunks;
        private int weatherRollIn;
        private boolean dimensionDenseFog;
        private FogData(RoxyFogConfig.Settings settings) {
            automatic = settings.automatic;
            startChunks = settings.start / 16;
            weatherRollIn = settings.weatherRollIn;
            dimensionDenseFog = settings.dimensionDenseFog;
        }
    }

    private static final class TfcStorage implements OptionStorage<TfcData> {
        private final TfcData data = new TfcData(TfcCompatConfig.get());
        @Override public TfcData getData() { return data; }
        @Override public void save() {
            TfcCompatConfig.setEnabled(data.enabled);
            TfcCompatConfig.setShowProgress(data.showProgress);
            TfcCompatConfig.save();
        }
    }

    private static final class TfcData {
        private boolean enabled;
        private boolean showProgress;
        private TfcData(TfcCompatConfig.Settings settings) {
            enabled = settings.enabled;
            showProgress = settings.showProgress;
        }
    }
    //?}
}
