package net.rasanovum.roxy.client;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.rasanovum.roxy.compat.RoxyVoxyRendererReloadCompat;
import net.rasanovum.roxy.fog.RoxyFogConfig;

public final class RoxyConfigScreen extends Screen {
    private final Screen parent;
    private final Object config;
    private final List<Field> fields = new ArrayList<>();
    private int page;
    private boolean changed;

    private RoxyConfigScreen(Screen parent, Object config) {
        super(Component.literal("Voxy"));
        this.parent = parent;
        this.config = config;
        for (String name : List.of("enabled", "enableRendering", "ingestEnabled", "sectionRenderDistance",
                "serviceThreads", "subDivisionSize", "useEnvironmentalFog", "dontUseSodiumBuilderThreads", "ssaoMode")) {
            try {
                fields.add(config.getClass().getField(name));
            } catch (NoSuchFieldException exception) {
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
        {
            for (Field field : fields.subList(page == 0 ? 0 : 6, page == 0 ? 6 : fields.size())) {
                String name = field.getName();
                if (field.getType() == boolean.class) {
                    addRenderableWidget(RoxyButton.builder(label(field), button -> {
                        write(field, !(boolean) read(field));
                        button.setMessage(label(field));
                    }).bounds(x, y, 310, 20).build());
                } else if (field.getType() == String.class) {
                    addRenderableWidget(RoxyButton.builder(label(field), button -> {
                        List<String> modes = List.of("AUTO", "BASIC", "BETTER", "BEST");
                        String next = modes.get((modes.indexOf(read(field).toString()) + 1) % modes.size());
                        write(field, next);
                        button.setMessage(label(field));
                    }).bounds(x, y, 310, 20).build());
                } else {
                    double minimum = name.equals("subDivisionSize") ? 28 : 1;
                    double maximum = switch (name) {
                        case "serviceThreads" -> Math.max(1, Runtime.getRuntime().availableProcessors());
                        case "subDivisionSize" -> 256;
                        default -> 512;
                    };
                    addRenderableWidget(new NumberSlider(x, y, title(field), minimum, maximum,
                            () -> ((Number) read(field)).doubleValue(), value -> {
                                if (field.getType() == int.class) write(field, (int) value);
                                else write(field, (float) value);
                            }));
                }
                y += 23;
            }
        }
        if (page == 1) {
            RoxyFogConfig.Settings fog = RoxyFogConfig.get();
            addRenderableWidget(RoxyButton.builder(Component.literal("Automatic fog: " + fog.automatic), button -> {
                fog.automatic = !fog.automatic;
                changed = true;
                button.setMessage(Component.literal("Automatic fog: " + fog.automatic));
            }).bounds(x, y, 310, 20).build());
            y += 23;
            addRenderableWidget(new NumberSlider(x, y, "Fog start (chunks)", 0, 511,
                    () -> fog.start / 16.0, value -> { fog.start = (int) value * 16; changed = true; }));
            y += 23;
            addRenderableWidget(new NumberSlider(x, y, "Weather fog (%)", 0, 100,
                    () -> fog.weatherRollIn, value -> { fog.weatherRollIn = (int) value; changed = true; }));
        }
        addRenderableWidget(RoxyButton.builder(Component.literal(page == 0 ? "Fog and lighting" : "General"), button -> {
            page = 1 - page;
            rebuildWidgets();
        }).bounds(x, height - 28, 150, 20).build());
        addRenderableWidget(RoxyButton.builder(Component.translatable("gui.done"), button -> onClose())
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
            case "useEnvironmentalFog" -> "Environmental fog";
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
                config.getClass().getMethod("save").invoke(config);
                RoxyFogConfig.save();
                Class<?> common = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon");
                Object instance = common.getMethod("getInstance").invoke(null);
                if (instance != null) instance.getClass().getMethod("updateDedicatedThreads").invoke(instance);
                if (minecraft.level != null) RoxyVoxyRendererReloadCompat.invokeImmediateVoxyReload(minecraft.levelRenderer);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to save Voxy settings", exception);
            }
        }
        minecraft.setScreen(parent);
    }

    @Override
    public void render(PoseStack graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        GuiComponent.drawCenteredString(graphics, font, title, width / 2, 18, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static final class NumberSlider extends AbstractSliderButton {
        private final String label;
        private final double minimum;
        private final double maximum;
        private final DoubleConsumer setter;

        private NumberSlider(int x, int y, String label, double minimum, double maximum,
                DoubleSupplier getter, DoubleConsumer setter) {
            super(x, y, 310, 20, Component.empty(), Math.max(0, Math.min(1, (getter.getAsDouble() - minimum) / Math.max(1, maximum - minimum))));
            this.label = label;
            this.minimum = minimum;
            this.maximum = maximum;
            this.setter = setter;
            updateMessage();
        }

        private int amount() {
            return (int) Math.round(minimum + value * (maximum - minimum));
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


