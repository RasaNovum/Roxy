package net.rasanovum.roxy.client;

import com.google.common.collect.ImmutableList;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import net.rasanovum.rosetta.loaders.Platform;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.rasanovum.roxy.compat.RoxyBetterFogCompat;
import net.rasanovum.roxy.compat.RoxyFogModCompat;
import net.rasanovum.roxy.fog.RoxyFogConfig;
import net.rasanovum.roxy.fog.RoxyVoxyFogPatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class RoxySodiumOptions {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static volatile boolean embeddiumRegistered;
    private static volatile boolean irisChecked;
    private static volatile Method irisGetInstance;
    private static volatile Method irisIsShaderPackInUse;

    private RoxySodiumOptions() {
    }

    public static synchronized void tryRegisterEmbeddiumListener() {
        if (embeddiumRegistered || !Platform.INSTANCE.isModLoaded("embeddium")) return;
        embeddiumRegistered = true;
        try {
            ClassLoader loader = RoxySodiumOptions.class.getClassLoader();
            Class<?> eventClass = Class.forName("org.embeddedt.embeddium.api.OptionGUIConstructionEvent", false, loader);
            Object bus = eventClass.getField("BUS").get(null);
            Method addPage = eventClass.getMethod("addPage", OptionPage.class);
            Consumer<Object> listener = event -> {
                try {
                    addPage.invoke(event, createPage());
                } catch (ReflectiveOperationException exception) {
                    LOGGER.warn("Unable to register Roxy page in Embeddium options screen", exception);
                }
            };
            Method addListener = null;
            for (Method method : bus.getClass().getMethods()) {
                if (method.getName().equals("addListener") && method.getParameterCount() == 1) {
                    addListener = method;
                    break;
                }
            }
            if (addListener != null) {
                addListener.invoke(bus, listener);
                LOGGER.info("Registered Roxy options page with Embeddium");
            }
        } catch (Throwable throwable) {
            LOGGER.warn("Could not attach Roxy options listener to Embeddium", throwable);
        }
    }

    public static Screen createConfigScreen(Screen parent) {
        if (Platform.INSTANCE.isModLoaded("embeddium")) {
            try {
                ClassLoader loader = RoxySodiumOptions.class.getClassLoader();
                Class<?> screenClass = Class.forName("org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen", false, loader);
                Constructor<?> ctor = screenClass.getConstructor(Screen.class, List.class);
                return (Screen) ctor.newInstance(parent, List.of(createPage()));
            } catch (Throwable ignored) {
            }
        }
        if (Platform.INSTANCE.isModLoaded("sodium")) {
            return SodiumOptionsGUI.createScreen(parent);
        }
        return parent;
    }

    public static void appendPageIfAbsent(List<OptionPage> pages) {
        if (pages == null) return;
        String target = Component.translatable("roxy.options.page").getString();
        for (OptionPage existing : pages) {
            if (existing != null && existing.getName() != null && target.equals(existing.getName().getString())) {
                return;
            }
        }
        pages.add(createPage());
    }

    public static OptionPage createPage() {
        List<OptionGroup> groups = new ArrayList<>();
        VoxyStorage voxyStorage = VoxyStorage.create();
        if (voxyStorage != null) {
            groups.add(voxyGroup(voxyStorage));
        }
        if (RoxyFogModCompat.supportedModPresent()) {
            groups.add(fogGroup(new FogStorage(), voxyStorage != null));
        } else {
            groups.add(terrainFogGroup(new TerrainFogStorage(), voxyStorage != null));
        }
        return new OptionPage(Component.translatable("roxy.options.page"), ImmutableList.copyOf(groups));
    }

    private static OptionGroup voxyGroup(VoxyStorage storage) {
        OptionGroup.Builder group = OptionGroup.createBuilder();
        group.add(voxyBoolean(storage, "enabled"));
        group.add(voxyBoolean(storage, "enableRendering"));
        group.add(voxyBoolean(storage, "ingestEnabled"));
        group.add(voxyInteger(storage, "serviceThreads", 1, Math.max(1, Runtime.getRuntime().availableProcessors()), 1));
        group.add(voxyInteger(storage, "subDivisionSize", 28, 256, 1));
        group.add(voxyDistance(storage));
        group.add(voxyBoolean(storage, "dontUseSodiumBuilderThreads"));
        group.add(voxyEnum(storage, "ssaoMode"));
        return group.build();
    }

    private static OptionImpl<VoxyData, Boolean> voxyBoolean(VoxyStorage storage, String key) {
        return OptionImpl.createBuilder(Boolean.class, storage)
                .setName(Component.translatable("roxy.options." + key))
                .setTooltip(Component.translatable("roxy.options." + key + ".tooltip"))
                .setBinding((data, value) -> data.setBoolean(key, value), data -> data.getBoolean(key))
                .setControl(TickBoxControl::new)
                .setEnabled(true)
                .build();
    }

    private static OptionImpl<VoxyData, Integer> voxyInteger(VoxyStorage storage, String key, int min, int max, int step) {
        return OptionImpl.createBuilder(Integer.class, storage)
                .setName(Component.translatable("roxy.options." + key))
                .setTooltip(Component.translatable("roxy.options." + key + ".tooltip"))
                .setBinding(
                        (data, value) -> {
                            if (key.equals("subDivisionSize")) data.set(key, Float.valueOf(value.floatValue()));
                            else data.set(key, value);
                        },
                        data -> clampStep(((Number) data.get(key)).intValue(), min, max, step)
                )
                .setControl(option -> new SliderControl(option, min, max, step, ControlValueFormatter.number()))
                .setEnabled(true)
                .build();
    }

    private static OptionImpl<VoxyData, Integer> voxyDistance(VoxyStorage storage) {
        return OptionImpl.createBuilder(Integer.class, storage)
                .setName(Component.translatable("roxy.options.sectionRenderDistance"))
                .setTooltip(Component.translatable("roxy.options.sectionRenderDistance.tooltip"))
                .setBinding(
                        (data, value) -> data.set("sectionRenderDistance", value / 32.0F),
                        data -> clampStep(Math.round(((Number) data.get("sectionRenderDistance")).floatValue() * 32), 20, 2048, 2)
                )
                .setControl(option -> new SliderControl(option, 20, 2048, 2, ControlValueFormatter.number()))
                .setEnabled(true)
                .build();
    }

    private static int clampStep(int value, int min, int max, int step) {
        int clamped = Math.max(min, Math.min(max, value));
        if (step <= 1) return clamped;
        return min + ((clamped - min) / step) * step;
    }

    private static OptionImpl<VoxyData, SsaoMode> voxyEnum(VoxyStorage storage, String key) {
        return OptionImpl.createBuilder(SsaoMode.class, storage)
                .setName(Component.translatable("roxy.options." + key))
                .setTooltip(Component.translatable("roxy.options." + key + ".tooltip"))
                .setBinding((data, value) -> data.set(key, value.name()), data -> SsaoMode.from((String) data.get(key)))
                .setControl(option -> new CyclingControl<>(option, SsaoMode.class))
                .setEnabled(true)
                .build();
    }

    private static OptionGroup fogGroup(FogStorage storage, boolean voxyAvailable) {
        boolean available = fogAvailable(voxyAvailable);
        OptionGroup.Builder group = OptionGroup.createBuilder();
        group.add(booleanOption("roxy.fog.automatic", fogTooltip("automatic.tooltip"), storage,
                (data, value) -> data.automatic = value, data -> data.automatic, available));
        group.add(integerOption("roxy.fog.start", fogTooltip("start.tooltip"), storage, 0, 511, 1,
                ControlValueFormatter.translateVariable("roxy.fog.chunks"),
                (data, value) -> data.startChunks = value, data -> data.startChunks, available));
        group.add(integerOption("roxy.fog.weather_roll_in", fogTooltip("weather_roll_in.tooltip"), storage, 0, 100, 1,
                ControlValueFormatter.percentage(),
                (data, value) -> data.weatherRollIn = value, data -> data.weatherRollIn, available));
        group.add(booleanOption("roxy.fog.dimension_dense_fog", fogTooltip("dimension_dense_fog.tooltip"), storage,
                (data, value) -> data.dimensionDenseFog = value, data -> data.dimensionDenseFog, available));
        return group.build();
    }

    private static OptionGroup terrainFogGroup(TerrainFogStorage storage, boolean voxyAvailable) {
        boolean available = terrainFogAvailable(voxyAvailable);
        OptionGroup.Builder group = OptionGroup.createBuilder();
        group.add(booleanOption("roxy.fog.terrain_enabled", terrainFogTooltip("terrain_enabled.tooltip"), storage,
                (data, value) -> data.enabled = value, data -> data.enabled, available));
        group.add(integerOption("roxy.fog.start", terrainFogTooltip("start.tooltip"), storage, 0, 511, 1,
                ControlValueFormatter.translateVariable("roxy.fog.chunks"),
                (data, value) -> data.startChunks = value, data -> data.startChunks, available));
        group.add(booleanOption("roxy.fog.dimension_dense_fog", terrainFogTooltip("dimension_dense_fog.tooltip"), storage,
                (data, value) -> data.dimensionDenseFog = value, data -> data.dimensionDenseFog, available));
        return group.build();
    }

    private static <S> OptionImpl<S, Boolean> booleanOption(
            String labelKey,
            Component tooltip,
            OptionStorage<S> storage,
            BiConsumer<S, Boolean> setter,
            Function<S, Boolean> getter,
            boolean enabled
    ) {
        return OptionImpl.createBuilder(Boolean.class, storage)
                .setName(Component.translatable(labelKey))
                .setTooltip(tooltip)
                .setBinding(setter, getter)
                .setControl(TickBoxControl::new)
                .setEnabled(enabled)
                .build();
    }

    private static <S> OptionImpl<S, Integer> integerOption(
            String labelKey,
            Component tooltip,
            OptionStorage<S> storage,
            int min,
            int max,
            int step,
            ControlValueFormatter formatter,
            BiConsumer<S, Integer> setter,
            Function<S, Integer> getter,
            boolean enabled
    ) {
        return OptionImpl.createBuilder(Integer.class, storage)
                .setName(Component.translatable(labelKey))
                .setTooltip(tooltip)
                .setBinding(setter, getter)
                .setControl(option -> new SliderControl(option, min, max, step, formatter))
                .setEnabled(enabled)
                .build();
    }

    private static Component fogTooltip(String key) {
        Component description = Component.translatable("roxy.fog." + key);
        if (RoxyBetterFogCompat.available()) {
            return Component.translatable("roxy.fog.betterfog_settings").copy().append("\n\n").append(description);
        }
        return RoxyFogModCompat.supportedModPresent() ? description
                : Component.translatable("roxy.fog.requires_mod").copy().append("\n\n").append(description);
    }

    private static Component terrainFogTooltip(String key) {
        Component description = Component.translatable("roxy.fog." + key);
        if (RoxyBetterFogCompat.available()) {
            return Component.translatable("roxy.fog.betterfog_settings").copy().append("\n\n").append(description);
        }
        return description;
    }

    private static boolean fogAvailable(boolean voxyAvailable) {
        if (RoxyBetterFogCompat.available() || !RoxyFogModCompat.supportedModPresent() || shadersActive()) return false;
        return RoxyVoxyFogPatch.optionsEnabled() && (!voxyAvailable || VoxyStorage.enabledForFog());
    }

    private static boolean terrainFogAvailable(boolean voxyAvailable) {
        if (RoxyBetterFogCompat.available() || !RoxyFogModCompat.nativeTerrainFogAllowed() || shadersActive()) return false;
        return RoxyVoxyFogPatch.optionsEnabled() && voxyAvailable && VoxyStorage.enabledForFog();
    }

    private static boolean shadersActive() {
        if (!irisChecked) {
            synchronized (RoxySodiumOptions.class) {
                if (!irisChecked) {
                    try {
                        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", false, RoxySodiumOptions.class.getClassLoader());
                        irisGetInstance = api.getMethod("getInstance");
                        irisIsShaderPackInUse = api.getMethod("isShaderPackInUse");
                    } catch (ClassNotFoundException ignored) {
                    } catch (ReflectiveOperationException | LinkageError exception) {
                        irisChecked = true;
                        return true;
                    }
                    irisChecked = true;
                }
            }
        }
        Method getInstance = irisGetInstance;
        Method isInUse = irisIsShaderPackInUse;
        if (getInstance == null || isInUse == null) return false;
        try {
            Object instance = getInstance.invoke(null);
            return Boolean.TRUE.equals(isInUse.invoke(instance));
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

        private VoxyData(Map<String, Object> values) {
            this.values = values;
        }

        private Object get(String key) {
            return values.get(key);
        }

        private void set(String key, Object value) {
            values.put(key, value);
        }

        private boolean getBoolean(String key) {
            return Boolean.TRUE.equals(values.get(key));
        }

        private void setBoolean(String key, boolean value) {
            values.put(key, value);
        }
    }

    private static final class VoxyStorage implements OptionStorage<VoxyData> {
        private final Object config;
        private final Map<String, Object> initial = new LinkedHashMap<>();
        private final Map<String, Object> values = new LinkedHashMap<>();
        private final VoxyData data = new VoxyData(values);
        private final List<String> fields = List.of(
                "enabled", "enableRendering", "ingestEnabled", "sectionRenderDistance",
                "serviceThreads", "subDivisionSize", "dontUseSodiumBuilderThreads", "ssaoMode"
        );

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
                Class<?> type = Class.forName("me.cortex.voxy.client.config.VoxyConfig", false, RoxySodiumOptions.class.getClassLoader());
                return new VoxyStorage(type.getField("CONFIG").get(null));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                return null;
            }
        }

        private static boolean enabledForFog() {
            try {
                ClassLoader loader = RoxySodiumOptions.class.getClassLoader();
                Class<?> configType = Class.forName("me.cortex.voxy.client.config.VoxyConfig", false, loader);
                Object config = configType.getField("CONFIG").get(null);
                if (!configType.getField("enabled").getBoolean(config)) return false;
                Class<?> common = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false, loader);
                return Boolean.TRUE.equals(common.getMethod("isAvailable").invoke(null));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                return false;
            }
        }

        @Override
        public VoxyData getData() {
            return data;
        }

        @Override
        public void save() {
            try {
                Set<String> modified = new HashSet<>();
                for (String name : fields) {
                    Object value = values.get(name);
                    if (!Objects.equals(initial.get(name), value)) {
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

        @Override
        public FogData getData() {
            return data;
        }

        @Override
        public void save() {
            RoxyFogConfig.Settings settings = RoxyFogConfig.get();
            settings.automatic = data.automatic;
            settings.start = data.startChunks * 16;
            settings.weatherRollIn = data.weatherRollIn;
            settings.dimensionDenseFog = data.dimensionDenseFog;
            settings.normalize();
            data.set(settings);
            RoxyFogConfig.save();
        }
    }

    private static final class TerrainFogStorage implements OptionStorage<TerrainFogData> {
        private final TerrainFogData data = new TerrainFogData(RoxyFogConfig.get());

        @Override
        public TerrainFogData getData() {
            return data;
        }

        @Override
        public void save() {
            RoxyFogConfig.Settings settings = RoxyFogConfig.get();
            settings.terrainEnabled = data.enabled;
            settings.start = data.startChunks * 16;
            settings.dimensionDenseFog = data.dimensionDenseFog;
            settings.normalize();
            data.set(settings);
            RoxyFogConfig.save();
        }
    }

    private static final class TerrainFogData {
        private boolean enabled;
        private int startChunks;
        private boolean dimensionDenseFog;

        private TerrainFogData(RoxyFogConfig.Settings settings) {
            set(settings);
        }

        private void set(RoxyFogConfig.Settings settings) {
            enabled = settings.terrainEnabled;
            startChunks = settings.start / 16;
            dimensionDenseFog = settings.dimensionDenseFog;
        }
    }

    private static final class FogData {
        private boolean automatic;
        private int startChunks;
        private int weatherRollIn;
        private boolean dimensionDenseFog;

        private FogData(RoxyFogConfig.Settings settings) {
            set(settings);
        }

        private void set(RoxyFogConfig.Settings settings) {
            automatic = settings.automatic;
            startChunks = settings.start / 16;
            weatherRollIn = settings.weatherRollIn;
            dimensionDenseFog = settings.dimensionDenseFog;
        }
    }
}
