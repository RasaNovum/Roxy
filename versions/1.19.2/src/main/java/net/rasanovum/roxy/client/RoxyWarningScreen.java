package net.rasanovum.roxy.client;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class RoxyWarningScreen extends Screen {
    private final Screen parent;
    private final List<RoxyClientWarnings.Warning> warnings;
    private final String version;
    private Checkbox dismiss;
    private Button quit;
    private Button proceed;
    private Button setupGuide;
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
        dismiss = new Checkbox(this.width / 2 - 100, buttonsY - 27, 200, 20,
                Component.literal("Don't show this screen again"), false);
        addRenderableWidget(dismiss);
        boolean showSetupGuide = warnings.stream().anyMatch(RoxyClientWarnings.Warning::macOSSetup);
        int buttonWidth = showSetupGuide ? 98 : 150;
        quit = RoxyButton.builder(Component.literal("Quit Game"), ignored -> quitGame())
                .bounds(this.width / 2 - 154, buttonsY, buttonWidth, 20)
                .build();
        proceed = RoxyButton.builder(Component.literal("Continue"), ignored -> continueToMenu())
                .bounds(this.width / 2 + (showSetupGuide ? 56 : 4), buttonsY, buttonWidth, 20)
                .build();
        addRenderableWidget(quit);
        addRenderableWidget(proceed);
        if (showSetupGuide) {
            setupGuide = RoxyButton.builder(Component.literal("Setup Guide"),
                            ignored -> minecraft.setScreen(new ConfirmLinkScreen(accepted -> {
                                if (accepted) net.minecraft.Util.getPlatform().openUri(RoxyClientWarnings.MACOS_GUIDE_URL);
                                minecraft.setScreen(this);
                            }, RoxyClientWarnings.MACOS_GUIDE_URL, true)))
                    .bounds(this.width / 2 - 52, buttonsY, 104, 20)
                    .build();
            addRenderableWidget(setupGuide);
        } else {
            setupGuide = null;
        }
        updateContentLayout();
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        super.resize(minecraft, width, height);
        updateContentLayout();
    }

    @Override
    public void render(PoseStack graphics, int mouseX, int mouseY, float partialTick) {
        GuiComponent.fill(graphics, 0, 0, this.width, this.height, 0xFF240B0B);
        GuiComponent.fill(graphics, 0, 0, this.width, 50, 0xFF4A1B1B);
        GuiComponent.fill(graphics, 0, 49, this.width, 51, 0xFF8C3333);
        GuiComponent.fill(graphics, 0, this.height - 72, this.width, this.height, 0xFF4A1B1B);
        GuiComponent.fill(graphics, 0, this.height - 74, this.width, this.height - 72, 0xFF8C3333);

        dismiss.render(graphics, mouseX, mouseY, partialTick);
        quit.render(graphics, mouseX, mouseY, partialTick);
        proceed.render(graphics, mouseX, mouseY, partialTick);
        if (setupGuide != null) setupGuide.render(graphics, mouseX, mouseY, partialTick);

        GuiComponent.drawCenteredString(graphics, this.font, this.title, this.width / 2, 15, 0xFFFF5555);
        GuiComponent.drawCenteredString(graphics, 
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
            for (RoxyClientWarnings.Warning warning : warnings) {
                y = drawWrapped(graphics, warning.title(), contentX, y, contentWidth, 0xFFFFFFFF);
                y += 2;
                y = drawWrapped(graphics, warning.tooltip(), contentX, y, contentWidth, 0xFFB8B8B8);
                y += 14;
            }
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        }
        renderScrollbar(graphics);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (mouseX >= contentX && mouseX < Math.min(this.width, contentX + contentWidth + 12)
                && mouseY >= contentTop && mouseY < contentBottom && maxScroll() > 0) {
            scrollOffset = Mth.clamp(scrollOffset - scrollY * 12.0, 0.0, (double) maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (maxScroll() > 0) {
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
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void updateContentLayout() {
        contentTop = 66;
        contentBottom = Math.max(contentTop + 1, this.height - 82);
        contentWidth = Math.min(720, Math.max(1, this.width - 64));
        contentX = (this.width - contentWidth) / 2;
        contentHeight = warningContentHeight(contentWidth);
        scrollOffset = Mth.clamp(scrollOffset, 0.0, (double) maxScroll());
    }

    private void renderScrollbar(PoseStack graphics) {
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

    private int warningContentHeight(int width) {
        int y = 0;
        for (RoxyClientWarnings.Warning warning : warnings) {
            y += wrappedHeight(warning.title(), width);
            y += 2;
            y += wrappedHeight(warning.tooltip(), width);
            y += 14;
        }
        return y;
    }

    private int wrappedHeight(FormattedText text, int width) {
        return this.font.split(text, width).size() * (this.font.lineHeight + 1);
    }

    private int maxScroll() {
        return Math.max(0, contentHeight - (contentBottom - contentTop));
    }

    private int drawWrapped(PoseStack graphics, FormattedText text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : this.font.split(text, width)) {
            GuiComponent.drawString(graphics, this.font, line, x, y, color);
            y += this.font.lineHeight + 1;
        }
        return y;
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
        if (dismiss != null && dismiss.selected()) RoxyClientWarnings.dismiss(version, warnings);
    }
}




