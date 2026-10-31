package net.rasanovum.roxy.client;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.rasanovum.roxy.tfc.TfcCompatConfig;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.rasanovum.roxy.compat.RoxyVoxyRendererReloadCompat;
import net.rasanovum.roxy.patch.RoxyVoxyRenderPatch;
import net.rasanovum.roxy.fog.RoxyFogConfig;
import net.rasanovum.roxy.compat.RoxyFogModCompat;

public final class RoxyConfigScreen extends Screen {
    private final Screen parent;
    private final Object config;
    private final List<Field> fields = new ArrayList<>();
    private final Map<String, Object> initialValues = new HashMap<>();
    private int page;
    private boolean changed;

    private RoxyConfigScreen(Screen parent, Object config) {
        super(Component.literal("Voxy"));
        this.parent = parent;
        this.config = config;
        for (String name : List.of("enabled", "enableRendering", "ingestEnabled", "sectionRenderDistance",
                "serviceThreads", "subDivisionSize", "dontUseSodiumBuilderThreads", "ssaoMode")) {
            try {
                Field field = config.getClass().getField(name);
                fields.add(field);
                initialValues.put(name, field.get(config));
            } catch (NoSuchFieldException | IllegalAccessException exception) {
                throw new IllegalStateException("Missing Voxy setting " + name, exception);
            }
        }
    }

    public static Screen create(Screen parent) {
        try {
            Class<?> type = Class.forName("me.cortex.voxy.client.config.VoxyConfig");
            return new RoxyConfigScreen(parent, type.getField("CONFIG").get(null));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to open Voxy settings", exception);
        }
    }

    @Override
    protected void init() {
        int x = width / 2 - 155;
        int y = 42;
        if (page < 2) {
            for (Field field : fields.subList(page == 0 ? 0 : 6, page == 0 ? 6 : fields.size())) {
                String name = field.getName();
                if (field.getType() == boolean.class) {
                    addRenderableWidget(Button.builder(label(field), button -> {
                        write(field, !(boolean) read(field));
                        button.setMessage(label(field));
                    }).bounds(x, y, 310, 20).build());
                } else if (field.getType() == String.class) {
                    addRenderableWidget(Button.builder(label(field), button -> {
                        List<String> modes = List.of("AUTO", "BASIC", "BETTER", "BEST");
                        String next = modes.get((modes.indexOf(read(field).toString()) + 1) % modes.size());
                        write(field, next);
                        button.setMessage(label(field));
                    }).bounds(x, y, 310, 20).build());
                } else {
                    double minimum = switch (name) {
                        case "subDivisionSize" -> 28;
                        case "sectionRenderDistance" -> 20;
                        default -> 1;
                    };
                    double maximum = switch (name) {
                        case "serviceThreads" -> Math.max(1, Runtime.getRuntime().availableProcessors());
                        case "subDivisionSize" -> 256;
                        default -> 2048;
                    };
                    addRenderableWidget(new NumberSlider(x, y, title(field), minimum, maximum,
                            name.equals("sectionRenderDistance") ? 2 : 1,
                            () -> ((Number) read(field)).doubleValue() * (name.equals("sectionRenderDistance") ? 32 : 1), value -> {
                                if (name.equals("sectionRenderDistance")) write(field, (float) (value / 32));
                                else if (field.getType() == int.class) write(field, (int) value);
                                else write(field, (float) value);
                            }));
                }
                y += 23;
            }
        }
        if (page == 1 && RoxyFogModCompat.supportedModPresent()) {
            RoxyFogConfig.Settings fog = RoxyFogConfig.get();
            addRenderableWidget(Button.builder(Component.literal("Automatic fog: " + fog.automatic), button -> {
                fog.automatic = !fog.automatic;
                changed = true;
                button.setMessage(Component.literal("Automatic fog: " + fog.automatic));
            }).bounds(x, y, 310, 20).build());
            y += 23;
            addRenderableWidget(new NumberSlider(x, y, "Fog start (chunks)", 0, 511, 1,
                    () -> fog.start / 16.0, value -> { fog.start = (int) value * 16; changed = true; }));
            y += 23;
            addRenderableWidget(new NumberSlider(x, y, "Weather fog (%)", 0, 100, 1,
                    () -> fog.weatherRollIn, value -> { fog.weatherRollIn = (int) value; changed = true; }));
        }
        if (page == 2) {
            TfcCompatConfig.Settings tfc = TfcCompatConfig.get();
            addRenderableWidget(CycleButton.onOffBuilder(tfc.enabled).create(x, y, 310, 20,
                    Component.translatable("roxy.tfc.day_cycle"), (button, value) -> {
                        TfcCompatConfig.setEnabled(value);
                        changed = true;
                    }));
            addRenderableWidget(CycleButton.onOffBuilder(tfc.showProgress).create(x, y + 23, 310, 20,
                    Component.translatable("roxy.tfc.show_progress"), (button, value) -> {
                        TfcCompatConfig.setShowProgress(value);
                        changed = true;
                    }));
        }
        String nextPage = page == 0 ? (RoxyFogModCompat.supportedModPresent() ? "Fog and lighting" : "Lighting") : page == 1 && TfcCompatConfig.installed() ? "TFC LOD updates" : "General";
        addRenderableWidget(Button.builder(Component.literal(nextPage), button -> {
            page = (page + 1) % (TfcCompatConfig.installed() ? 3 : 2);
            rebuildWidgets();
        }).bounds(x, height - 28, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(x + 160, height - 28, 150, 20).build());
    }

    private String title(Field field) {
        return switch (field.getName()) {
            case "enabled" -> "Voxy";
            case "enableRendering" -> "LOD rendering";
            case "ingestEnabled" -> "Record loaded chunks";
            case "sectionRenderDistance" -> "Render distance (chunks)";
            case "serviceThreads" -> "Worker threads";
            case "subDivisionSize" -> "LOD subdivision size";
            case "dontUseSodiumBuilderThreads" -> "Separate builder threads";
            default -> "Ambient occlusion";
        };
    }

    private Component label(Field field) {
        Object value = read(field);
        return Component.literal(title(field) + ": " + (value instanceof Boolean flag ? flag ? "ON" : "OFF" : value));
    }

    private Object read(Field field) {
        try {
            return field.get(config);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void write(Field field, Object value) {
        try {
            field.set(config, value);
            changed = true;
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Override
    public void onClose() {
        if (changed) {
            try {
                Set<String> modified = new HashSet<>();
                for (Field field : fields) {
                    if (!Objects.equals(initialValues.get(field.getName()), field.get(config))) modified.add(field.getName());
                }
                if (!modified.isEmpty()) config.getClass().getMethod("save").invoke(config);
                if (RoxyFogModCompat.supportedModPresent()) RoxyFogConfig.save();
                if (TfcCompatConfig.installed()) TfcCompatConfig.save();
                if (!modified.isEmpty()) applyVoxyChanges(modified);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to apply Voxy settings", exception);
            }
        }
        minecraft.setScreen(parent);
    }

    private void applyVoxyChanges(Set<String> modified) throws ReflectiveOperationException {
        Class<?> common = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon");
        Object instance = common.getMethod("getInstance").invoke(null);
        boolean enabledChanged = modified.contains("enabled");
        boolean enabled = config.getClass().getField("enabled").getBoolean(config);
        if (enabledChanged && !enabled) {
            RoxyVoxyRenderPatch.prepareFullInstanceReload();
            if (minecraft.levelRenderer != null) {
                minecraft.levelRenderer.getClass().getMethod("voxy$shutdownRenderer").invoke(minecraft.levelRenderer);
            }
            common.getMethod("shutdownInstance").invoke(null);
            instance = null;
        } else if (enabledChanged && enabled && instance == null) {
            Class<?> session = Class.forName("me.cortex.voxy.client.ClientSessionEvents");
            if (session.getField("inSession").getBoolean(null)) {
                common.getMethod("createInstance").invoke(null);
                instance = common.getMethod("getInstance").invoke(null);
            }
        }
        if (instance != null && (modified.contains("serviceThreads") || modified.contains("dontUseSodiumBuilderThreads"))) {
            instance.getClass().getMethod("updateDedicatedThreads").invoke(instance);
        }
        if (!enabledChanged && modified.contains("enableRendering") && minecraft.levelRenderer != null) {
            boolean rendering = config.getClass().getField("enableRendering").getBoolean(config);
            if (!enabled || !rendering) {
                minecraft.levelRenderer.getClass().getMethod("voxy$shutdownRenderer").invoke(minecraft.levelRenderer);
            } else if (minecraft.level != null && instance != null) {
                Class<?> bridge = Class.forName("me.cortex.voxy.client.core.IGetVoxyRenderSystem");
                if (bridge.getMethod("getNullable").invoke(null) == null) {
                    minecraft.levelRenderer.getClass().getMethod("voxy$createRenderer").invoke(minecraft.levelRenderer);
                }
            }
        }
        boolean reloadRenderer = enabledChanged || modified.contains("dontUseSodiumBuilderThreads") || modified.contains("ssaoMode");
        if (minecraft.level != null && reloadRenderer) {
            RoxyVoxyRendererReloadCompat.invokeImmediateVoxyReload(minecraft.levelRenderer);
        } else if (minecraft.level != null && modified.contains("sectionRenderDistance")) {
            Class<?> bridge = Class.forName("me.cortex.voxy.client.core.IGetVoxyRenderSystem");
            Object renderer = bridge.getMethod("getNullable").invoke(null);
            if (renderer != null) {
                float distance = config.getClass().getField("sectionRenderDistance").getFloat(config);
                renderer.getClass().getMethod("setRenderDistance", float.class).invoke(renderer, distance);
            }
        }
        if (enabledChanged || modified.contains("enableRendering")) {
            Class.forName("me.cortex.voxy.client.core.util.IrisUtil").getMethod("reload").invoke(null);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 18, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static final class NumberSlider extends AbstractSliderButton {
        private final String label;
        private final double minimum;
        private final double maximum;
        private final int step;
        private final DoubleConsumer setter;

        private NumberSlider(int x, int y, String label, double minimum, double maximum, int step,
                DoubleSupplier getter, DoubleConsumer setter) {
            super(x, y, 310, 20, Component.empty(), Math.max(0, Math.min(1, (getter.getAsDouble() - minimum) / Math.max(1, maximum - minimum))));
            this.label = label;
            this.minimum = minimum;
            this.maximum = maximum;
            this.step = step;
            this.setter = setter;
            updateMessage();
        }

        private int amount() {
            return (int) (minimum + Math.round(value * (maximum - minimum) / step) * step);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(String.format(Locale.ROOT, "%s: %d", label, amount())));
        }

        @Override
        protected void applyValue() {
            setter.accept(amount());
        }
    }
}

