package net.rasanovum.roxy.client;

//? if fabric {
/*import net.minecraft.Util;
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
*///?} else {
import net.minecraft.client.Minecraft;
//? if <=1.19.2 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.11 {
/*import net.minecraft.client.input.KeyEvent;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class RoxyWarningScreen extends Screen {
    private final Screen parent;
    private final List<RoxyClientWarnings.Warning> warnings;
    private final String version;
    private Checkbox dismiss;
    private boolean dismissSelected;
    private List<CachedWarning> cachedWarnings = List.of();
    private double scrollOffset;
    private int contentX;
    private int contentWidth;
    private int contentTop;
    private int contentBottom;
    private int contentHeight;

    public RoxyWarningScreen(Screen parent, List<RoxyClientWarnings.Warning> warnings, String version) {
        super(Component.literal("Potential Roxy Issues Detected"));
        this.parent = parent;
        this.warnings = List.copyOf(warnings);
        this.version = version;
    }

    @Override
    protected void init() {
        int buttonsY = this.height - 34;
        //? if <=1.20.1 {
        /*dismiss = new Checkbox(this.width / 2 - 100, buttonsY - 27, 200, 20,
                Component.literal("Don't show this screen again"), dismissSelected);
        *///?} else {
        dismiss = Checkbox.builder(Component.literal("Don't show this screen again"), this.font)
                .pos(0, buttonsY - 27)
                .selected(dismissSelected)
                .onValueChange((box, selected) -> dismissSelected = selected)
                .build();
        dismiss.setPosition(Math.max(8, (this.width - dismiss.getWidth()) / 2), buttonsY - 27);
        //?}
        addRenderableWidget(dismiss);
        boolean showGlaLink = warnings.stream().anyMatch(RoxyClientWarnings.Warning::glaLink);
        if (showGlaLink) {
            int gap = 6;
            int totalWidth = Math.min(312, Math.max(96, this.width - 24));
            int buttonWidth = Math.max(28, (totalWidth - gap * 2) / 3);
            int rowWidth = buttonWidth * 3 + gap * 2;
            int startX = (this.width - rowWidth) / 2;
            addRenderableWidget(makeButton(Component.literal("Quit Game"), ignored -> quitGame(),
                    startX, buttonsY, buttonWidth, 20));
            addRenderableWidget(makeGlaButton(startX + buttonWidth + gap, buttonsY, buttonWidth, 20));
            addRenderableWidget(makeButton(Component.literal("Continue"), ignored -> continueToMenu(),
                    startX + (buttonWidth + gap) * 2, buttonsY, buttonWidth, 20));
        } else {
            int gap = 8;
            int totalWidth = Math.min(308, Math.max(80, this.width - 24));
            int buttonWidth = Math.max(36, (totalWidth - gap) / 2);
            int rowWidth = buttonWidth * 2 + gap;
            int startX = (this.width - rowWidth) / 2;
            addRenderableWidget(makeButton(Component.literal("Quit Game"), ignored -> quitGame(),
                    startX, buttonsY, buttonWidth, 20));
            addRenderableWidget(makeButton(Component.literal("Continue"), ignored -> continueToMenu(),
                    startX + buttonWidth + gap, buttonsY, buttonWidth, 20));
        }
        updateContentLayout();
    }

    private Button makeButton(Component label, Button.OnPress onPress, int x, int y, int width, int height) {
        //? if <=1.19.2 {
        /*return RoxyButton.builder(label, onPress).bounds(x, y, width, height).build();
        *///?} else {
        return Button.builder(label, onPress).bounds(x, y, width, height).build();
        //?}
    }

    private Button makeGlaButton(int x, int y, int width, int height) {
        //? if <=1.19.2 {
        /*return RoxyButton.builder(Component.literal("Get GLA"),
                        ignored -> minecraft.setScreen(new ConfirmLinkScreen(accepted -> {
                            if (accepted) net.minecraft.Util.getPlatform().openUri(RoxyClientWarnings.GLA_URL);
                            minecraft.setScreen(this);
                        }, RoxyClientWarnings.GLA_URL, true)))
                .bounds(x, y, width, height)
                .build();
        *///?} else if <=1.20.1 {
        /*return Button.builder(Component.literal("Get GLA"),
                        ConfirmLinkScreen.confirmLink(RoxyClientWarnings.GLA_URL, this, true))
                .bounds(x, y, width, height)
                .build();
        *///?} else {
        return Button.builder(Component.literal("Get GLA"),
                        ConfirmLinkScreen.confirmLink(this, RoxyClientWarnings.GLA_URL))
                .bounds(x, y, width, height)
                .build();
        //?}
    }

    //? if >=1.21.11 {
    /*@Override
    public void resize(int width, int height) {
        if (dismiss != null) dismissSelected = dismiss.selected();
        super.resize(width, height);
        updateContentLayout();
    }
    *///?} else {
    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        if (dismiss != null) dismissSelected = dismiss.selected();
        super.resize(minecraft, width, height);
        updateContentLayout();
    }
    //?}

    //? if <=1.19.2 {
    /*@Override
    public void render(PoseStack graphics, int mouseX, int mouseY, float partialTick) {
        GuiComponent.fill(graphics, 0, 0, this.width, this.height, 0xFF240B0B);
        GuiComponent.fill(graphics, 0, 0, this.width, 50, 0xFF4A1B1B);
        GuiComponent.fill(graphics, 0, 49, this.width, 51, 0xFF8C3333);
        GuiComponent.fill(graphics, 0, this.height - 72, this.width, this.height, 0xFF4A1B1B);
        GuiComponent.fill(graphics, 0, this.height - 74, this.width, this.height - 72, 0xFF8C3333);

        super.render(graphics, mouseX, mouseY, partialTick);

        GuiComponent.drawCenteredString(graphics, this.font, this.title, this.width / 2, 15, 0xFFFF5555);
        GuiComponent.drawCenteredString(
                graphics,
                this.font,
                Component.literal(warnings.size() + (warnings.size() == 1 ? " potential issue was detected" : " potential issues were detected")),
                this.width / 2,
                30,
                0xFFFF7777
        );

        scrollOffset = Mth.clamp(scrollOffset, 0.0, (double) maxScroll());
        GuiComponent.enableScissor(contentX, contentTop, contentX + contentWidth, contentBottom);
        try {
            int y = contentTop - (int) Math.round(scrollOffset);
            for (CachedWarning warning : cachedWarnings) {
                y = drawLines(graphics, warning.titleLines(), contentX, y, 0xFFFFFFFF);
                y += 2;
                y = drawLines(graphics, warning.tooltipLines(), contentX, y, 0xFFB8B8B8);
                y += 14;
            }
        } finally {
            RenderSystem.disableScissor();
        }
        renderScrollbar(graphics);
    }
    *///?} else if <=1.20.1 {
    /*@Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFF240B0B);
        graphics.fill(0, 0, this.width, 50, 0xFF4A1B1B);
        graphics.fill(0, 49, this.width, 51, 0xFF8C3333);
        graphics.fill(0, this.height - 72, this.width, this.height, 0xFF4A1B1B);
        graphics.fill(0, this.height - 74, this.width, this.height - 72, 0xFF8C3333);

        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFF5555);
        graphics.drawCenteredString(
                this.font,
                Component.literal(warnings.size() + (warnings.size() == 1 ? " potential issue was detected" : " potential issues were detected")),
                this.width / 2,
                30,
                0xFFFF7777
        );

        scrollOffset = Mth.clamp(scrollOffset, 0.0, (double) maxScroll());
        graphics.enableScissor(contentX, contentTop, contentX + contentWidth, contentBottom);
        try {
            int y = contentTop - (int) Math.round(scrollOffset);
            for (CachedWarning warning : cachedWarnings) {
                y = drawLines(graphics, warning.titleLines(), contentX, y, 0xFFFFFFFF);
                y += 2;
                y = drawLines(graphics, warning.tooltipLines(), contentX, y, 0xFFB8B8B8);
                y += 14;
            }
        } finally {
            graphics.disableScissor();
        }
        renderScrollbar(graphics);
    }
    *///?} else {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFF240B0B);
        graphics.fill(0, 0, this.width, 50, 0xFF4A1B1B);
        graphics.fill(0, 49, this.width, 51, 0xFF8C3333);
        graphics.fill(0, this.height - 72, this.width, this.height, 0xFF4A1B1B);
        graphics.fill(0, this.height - 74, this.width, this.height - 72, 0xFF8C3333);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFF5555);
        graphics.drawCenteredString(
                this.font,
                Component.literal(warnings.size() + (warnings.size() == 1 ? " potential issue was detected" : " potential issues were detected")),
                this.width / 2,
                30,
                0xFFFF7777
        );

        scrollOffset = Mth.clamp(scrollOffset, 0.0, (double) maxScroll());
        graphics.enableScissor(contentX, contentTop, contentX + contentWidth, contentBottom);
        try {
            int y = contentTop - (int) Math.round(scrollOffset);
            for (CachedWarning warning : cachedWarnings) {
                y = drawLines(graphics, warning.titleLines(), contentX, y, 0xFFFFFFFF);
                y += 2;
                y = drawLines(graphics, warning.tooltipLines(), contentX, y, 0xFFB8B8B8);
                y += 14;
            }
        } finally {
            graphics.disableScissor();
        }
        renderScrollbar(graphics);
    }
    //?}

    //? if <=1.20.1 {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (mouseX >= contentX && mouseX < Math.min(this.width, contentX + contentWidth + 12)
                && mouseY >= contentTop && mouseY < contentBottom && maxScroll() > 0) {
            scrollOffset = Mth.clamp(scrollOffset - scrollY * 12.0, 0.0, (double) maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }
    *///?} else {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= contentX && mouseX < Math.min(this.width, contentX + contentWidth + 12)
                && mouseY >= contentTop && mouseY < contentBottom && maxScroll() > 0) {
            scrollOffset = Mth.clamp(scrollOffset - scrollY * 12.0, 0.0, (double) maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    //?}

    //? if >=1.21.11 {
    /*@Override
    public boolean keyPressed(KeyEvent event) {
        if (handleScrollKey(event.key())) return true;
        return super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleScrollKey(keyCode)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    //?}

    private boolean handleScrollKey(int keyCode) {
        if (maxScroll() <= 0) return false;
        int page = contentBottom - contentTop;
        if (keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            scrollOffset = Math.max(0.0, scrollOffset - page);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            scrollOffset = Math.min(maxScroll(), scrollOffset + page);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_HOME) {
            scrollOffset = 0.0;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_END) {
            scrollOffset = maxScroll();
            return true;
        }
        return false;
    }

    private void updateContentLayout() {
        contentTop = 66;
        contentBottom = Math.max(contentTop + 1, this.height - 82);
        contentWidth = Math.min(720, Math.max(1, this.width - 64));
        contentX = (this.width - contentWidth) / 2;
        List<CachedWarning> rebuilt = new ArrayList<>(warnings.size());
        int lineStep = this.font.lineHeight + 1;
        int totalHeight = 0;
        for (RoxyClientWarnings.Warning warning : warnings) {
            List<FormattedCharSequence> titleLines = this.font.split(warning.title(), contentWidth);
            List<FormattedCharSequence> tooltipLines = this.font.split(warning.tooltip(), contentWidth);
            rebuilt.add(new CachedWarning(titleLines, tooltipLines));
            totalHeight += titleLines.size() * lineStep + 2 + tooltipLines.size() * lineStep + 14;
        }
        cachedWarnings = rebuilt;
        contentHeight = totalHeight;
        scrollOffset = Mth.clamp(scrollOffset, 0.0, (double) maxScroll());
    }

    //? if <=1.19.2 {
    /*private void renderScrollbar(PoseStack graphics) {
        int maximumScroll = maxScroll();
        if (maximumScroll <= 0 || contentBottom <= contentTop + 2) return;

        int trackX = Math.min(this.width - 3, contentX + contentWidth + 4);
        int trackTop = contentTop + 1;
        int trackBottom = contentBottom - 1;
        int trackHeight = trackBottom - trackTop;
        if (trackHeight <= 0) return;
        int thumbHeight = Math.min(trackHeight, Math.max(8, trackHeight * (contentBottom - contentTop) / contentHeight));
        int thumbTravel = trackHeight - thumbHeight;
        int thumbY = trackTop + (int) Math.round(thumbTravel * scrollOffset / maximumScroll);
        GuiComponent.fill(graphics, trackX, trackTop, trackX + 2, trackBottom, 0x664A1B1B);
        GuiComponent.fill(graphics, trackX, thumbY, trackX + 2, thumbY + thumbHeight, 0xFFB8B8B8);
    }

    private int drawLines(PoseStack graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
        int lineStep = this.font.lineHeight + 1;
        for (FormattedCharSequence line : lines) {
            GuiComponent.drawString(graphics, this.font, line, x, y, color);
            y += lineStep;
        }
        return y;
    }
    *///?} else {
    private void renderScrollbar(GuiGraphics graphics) {
        int maximumScroll = maxScroll();
        if (maximumScroll <= 0 || contentBottom <= contentTop + 2) return;

        int trackX = Math.min(this.width - 3, contentX + contentWidth + 4);
        int trackTop = contentTop + 1;
        int trackBottom = contentBottom - 1;
        int trackHeight = trackBottom - trackTop;
        if (trackHeight <= 0) return;
        int thumbHeight = Math.min(trackHeight, Math.max(8, trackHeight * (contentBottom - contentTop) / contentHeight));
        int thumbTravel = trackHeight - thumbHeight;
        int thumbY = trackTop + (int) Math.round(thumbTravel * scrollOffset / maximumScroll);
        graphics.fill(trackX, trackTop, trackX + 2, trackBottom, 0x664A1B1B);
        graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, 0xFFB8B8B8);
    }

    private int drawLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
        int lineStep = this.font.lineHeight + 1;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.font, line, x, y, color);
            y += lineStep;
        }
        return y;
    }
    //?}

    private int maxScroll() {
        return Math.max(0, contentHeight - (contentBottom - contentTop));
    }

    @Override
    public void onClose() {
        continueToMenu();
    }

    private void continueToMenu() {
        saveDismissal();
        Minecraft.getInstance().setScreen(parent);
    }

    private void quitGame() {
        saveDismissal();
        Minecraft.getInstance().stop();
    }

    private void saveDismissal() {
        if (dismissSelected || (dismiss != null && dismiss.selected())) {
            RoxyClientWarnings.dismiss(version, warnings);
        }
    }

    private record CachedWarning(List<FormattedCharSequence> titleLines, List<FormattedCharSequence> tooltipLines) {
    }
}
//?}
