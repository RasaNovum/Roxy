package net.rasanovum.roxy.client;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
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
        group.add(bool(storage, "enabled", "Voxy"));
        group.add(bool(storage, "enableRendering", "LOD rendering"));
        group.add(bool(storage, "ingestEnabled", "Record loaded chunks"));
        group.add(integer(storage, "serviceThreads", "Worker threads", 1,
                Math.max(1, Runtime.getRuntime().availableProcessors()), 1));
        group.add(integer(storage, "subDivisionSize", "LOD subdivision size", 28, 256, 1));
        group.add(distance(storage));
        group.add(bool(storage, "dontUseSodiumBuilderThreads", "Separate builder threads"));
        group.add(enumOption(storage));
        return new OptionPage(Component.literal("Roxy"), ImmutableList.of(group.build()));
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
                        data -> ((Number) data.get(key)).intValue())
                .setControl(value -> new SliderControl(value, min, max, step, ControlValueFormatter.number()));
        return option.build();
    }

    private static OptionImpl<VoxyData, Integer> distance(VoxyStorage storage) {
        var option = OptionImpl.createBuilder(Integer.class, storage)
                .setName(Component.literal("Render distance (chunks)"))
                .setTooltip(Component.literal("Render distance in chunks"))
                .setBinding((data, value) -> data.set("sectionRenderDistance", value / 32.0F),
                        data -> Math.round(((Number) data.get("sectionRenderDistance")).floatValue() * 32))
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

}
