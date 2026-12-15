package net.rasanovum.roxy.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.rasanovum.rosetta.client.gui.GuiCompat;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.core.RoxyVoxyLocator;
import net.rasanovum.roxy.fabric.RoxyFabricClientHooks;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;

public final class RoxyWarningScreen extends Screen {
    private final Screen parent;
    private final Path roxyModsDir;
    private final Component body;
    private Component statusMessage;
    private int statusColor = 0xFFFFFF;

    public RoxyWarningScreen(Screen parent, Path roxyModsDir, RoxyBootstrapState.Status status) {
        super(Component.translatable("roxy.warning.voxy_missing.title"));
        this.parent = parent;
        this.roxyModsDir = roxyModsDir;
        this.body = status == RoxyBootstrapState.Status.UNSUPPORTED_MC_26_1_2
                ? Component.literal("Roxy skipped an unsupported Voxy jar built for Minecraft 26.1.2. Replace it with voxy-0.2.16-beta+1.21.11.jar inside mods/roxy/, or drag and drop the jar onto this window, then restart Minecraft.")
                : Component.translatable("roxy.warning.voxy_missing.body");
    }

    @Override
    protected void init() {
        int buttonWidth = 220;
        int buttonHeight = 20;
        int x = (this.width - buttonWidth) / 2;
        int baseY = Math.max(this.height / 2 + 12, 130);

        addRenderableWidget(Button.builder(
                Component.translatable("roxy.warning.open_modrinth"),
                button -> Util.getPlatform().openUri(URI.create(RoxyVoxyLocator.VOXY_MODRINTH_URL))
        ).bounds(x, baseY, buttonWidth, buttonHeight).build());

        addRenderableWidget(Button.builder(
                Component.translatable("roxy.warning.open_folder"),
                button -> {
                    if (roxyModsDir != null) {
                        Util.getPlatform().openFile(roxyModsDir.toFile());
                    }
                }
        ).bounds(x, baseY + 26, buttonWidth, buttonHeight).build());

        addRenderableWidget(Button.builder(
                Component.translatable("roxy.warning.continue"),
                button -> onClose()
        ).bounds(x, baseY + 52, buttonWidth, buttonHeight).build());
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        if (files == null || files.isEmpty() || roxyModsDir == null) return;
        for (Path file : files) {
            RoxyVoxyLocator.InstallResult result = RoxyVoxyLocator.installDroppedJar(file, roxyModsDir);
            if (result.status() == RoxyVoxyLocator.InstallStatus.INSTALLED) {
                statusMessage = Component.translatable("roxy.warning.drop_success", result.detail());
                statusColor = 0x55FF55;
                return;
            }
            if (result.status() == RoxyVoxyLocator.InstallStatus.UNSUPPORTED_MC_26_1_2) {
                statusMessage = Component.literal(result.detail());
                statusColor = 0xFF5555;
                return;
            }
        }
        statusMessage = Component.translatable("roxy.warning.drop_invalid");
        statusColor = 0xFF5555;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RoxyFabricClientHooks.renderWarningBackground(this, graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int y = Math.max(36, this.height / 2 - 90);
        GuiCompat.drawCenteredString(graphics, this.font, this.title, centerX, y, 0xFFAA00);
        y += 22;

        int wrapWidth = Math.min(this.width - 40, 360);
        for (FormattedCharSequence line : this.font.split(this.body, wrapWidth)) {
            graphics.drawCenteredString(this.font, line, centerX, y, 0xE0E0E0);
            y += 12;
        }
        if (roxyModsDir != null) {
            y += 6;
            GuiCompat.drawCenteredString(graphics, this.font, Component.literal(roxyModsDir.toString()), centerX, y, 0xAAAAAA);
            y += 14;
        }
        if (statusMessage != null) {
            y += 4;
            for (FormattedCharSequence line : this.font.split(statusMessage, wrapWidth)) {
                graphics.drawCenteredString(this.font, line, centerX, y, statusColor);
                y += 12;
            }
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }
}
