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
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.Control;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;

public final class RoxyEmbeddiumOptions {
    private RoxyEmbeddiumOptions() {}

    public static Screen createScreen(Screen parent) {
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
            @Override public me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage<?> getStorage() { return option.getStorage(); }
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

    private static int clampSlider(int value, int min, int max, int step) {
        int clamped = Math.max(min, Math.min(max, value));
        return step <= 1 ? clamped : min + ((clamped - min) / step) * step;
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
    }

    private static final class VoxyStorage implements OptionStorage<VoxyData> {
        private final Object config;
        private final Map<String, Object> initial = new LinkedHashMap<>();
        private final Map<String, Object> values = new LinkedHashMap<>();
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

        private boolean isFogRenderingEnabled() {
            return Boolean.TRUE.equals(values.get("enabled")) && Boolean.TRUE.equals(values.get("enableRendering"));
        }

        @Override public VoxyData getData() { return new VoxyData(values); }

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

    private static final class FogStorage implements OptionStorage<FogData> {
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

}
