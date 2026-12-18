package net.rasanovum.roxy.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.rasanovum.rosetta.client.gui.GuiCompat;
import net.rasanovum.roxy.fabric.RoxyFabricClientHooks;

import java.net.URI;
import java.util.List;

public final class RoxyMacOSWarningScreen extends Screen {
    private final Screen parent;
    private final RoxyClientWarnings.MacWarning warning;
    private final String version;
    private boolean dismissSelected;
    private Button dismissButton;

    public RoxyMacOSWarningScreen(Screen parent, RoxyClientWarnings.MacWarning warning, String version) {
        super(Component.literal("Potential Roxy Issues Detected"));
        this.parent = parent;
        this.warning = warning;
        this.version = version;
    }

    @Override
    protected void init() {
        int buttonsY = this.height - 34;
        dismissButton = Button.builder(dismissLabel(), button -> {
            dismissSelected = !dismissSelected;
            button.setMessage(dismissLabel());
        }).bounds((this.width - 220) / 2, buttonsY - 27, 220, 20).build();
        addRenderableWidget(dismissButton);

        if (warning.glaLink()) {
            int gap = 6;
            int totalWidth = Math.min(312, Math.max(96, this.width - 24));
            int buttonWidth = Math.max(28, (totalWidth - gap * 2) / 3);
            int rowWidth = buttonWidth * 3 + gap * 2;
            int startX = (this.width - rowWidth) / 2;
            addRenderableWidget(Button.builder(Component.literal("Quit Game"), ignored -> quitGame())
                    .bounds(startX, buttonsY, buttonWidth, 20)
                    .build());
            addRenderableWidget(Button.builder(Component.literal("Get GLA"),
                            ignored -> Util.getPlatform().openUri(URI.create(RoxyClientWarnings.GLA_URL)))
                    .bounds(startX + buttonWidth + gap, buttonsY, buttonWidth, 20)
                    .build());
            addRenderableWidget(Button.builder(Component.literal("Continue"), ignored -> continueToMenu())
                    .bounds(startX + (buttonWidth + gap) * 2, buttonsY, buttonWidth, 20)
                    .build());
        } else {
            int gap = 8;
            int totalWidth = Math.min(308, Math.max(80, this.width - 24));
            int buttonWidth = Math.max(36, (totalWidth - gap) / 2);
            int rowWidth = buttonWidth * 2 + gap;
            int startX = (this.width - rowWidth) / 2;
            addRenderableWidget(Button.builder(Component.literal("Quit Game"), ignored -> quitGame())
                    .bounds(startX, buttonsY, buttonWidth, 20)
                    .build());
            addRenderableWidget(Button.builder(Component.literal("Continue"), ignored -> continueToMenu())
                    .bounds(startX + buttonWidth + gap, buttonsY, buttonWidth, 20)
                    .build());
        }
    }

    private Component dismissLabel() {
        return Component.literal("Don't show again: " + (dismissSelected ? "ON" : "OFF"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RoxyFabricClientHooks.renderWarningBackground(this, graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int y = Math.max(36, this.height / 2 - 90);
        GuiCompat.drawCenteredString(graphics, this.font, this.title, centerX, y, 0xFFFF5555);
        y += 22;

        int wrapWidth = Math.min(this.width - 40, 420);
        List<FormattedCharSequence> titleLines = this.font.split(warning.title(), wrapWidth);
        for (FormattedCharSequence line : titleLines) {
            graphics.drawCenteredString(this.font, line, centerX, y, 0xFFFFAA00);
            y += 12;
        }
        y += 6;
        for (FormattedCharSequence line : this.font.split(warning.tooltip(), wrapWidth)) {
            graphics.drawCenteredString(this.font, line, centerX, y, 0xE0E0E0);
            y += 12;
        }
    }

    @Override
    public void onClose() {
        continueToMenu();
    }

    private void continueToMenu() {
        saveDismissal();
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    private void quitGame() {
        saveDismissal();
        if (this.minecraft != null) {
            this.minecraft.stop();
        }
    }

    private void saveDismissal() {
        if (dismissSelected) {
            RoxyClientWarnings.dismissMacWarning(version, warning.id());
        }
    }
}
