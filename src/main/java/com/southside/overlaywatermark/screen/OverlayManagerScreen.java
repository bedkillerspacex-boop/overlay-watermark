package com.southside.overlaywatermark.screen;

import com.southside.overlaywatermark.OverlayWatermarkMod;
import com.southside.overlaywatermark.overlay.OverlayManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class OverlayManagerScreen extends Screen {
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 130;
    private static final int BUTTON_WIDTH = 96;
    private static final int BUTTON_HEIGHT = 20;

    public OverlayManagerScreen() {
        super(Text.translatable("screen.overlay-watermark.title"));
    }

    @Override
    protected void init() {
        OverlayManager manager = OverlayWatermarkMod.getOverlayManager();
        if (manager != null) {
            manager.setManageMode(true);
            manager.setInteracting(false);
        }
    }

    @Override
    public void close() {
        OverlayManager manager = OverlayWatermarkMod.getOverlayManager();
        if (manager != null) {
            manager.setManageMode(false);
            manager.setInteracting(false);
            manager.setSelectedOverlay(null);
        }
        MinecraftClient.getInstance().setScreen(null);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = (height - PANEL_HEIGHT) / 2;
        int buttonX = panelX + PANEL_WIDTH - BUTTON_WIDTH - 16;
        int buttonY = panelY + PANEL_HEIGHT - BUTTON_HEIGHT - 14;
        if (isInside(mouseX, mouseY, buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = (height - PANEL_HEIGHT) / 2;
        int panelRight = panelX + PANEL_WIDTH;
        int panelBottom = panelY + PANEL_HEIGHT;

        context.fill(0, 0, width, height, 0x88000000);
        context.fill(panelX, panelY, panelRight, panelBottom, 0xF01E1F22);
        context.drawBorder(panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, 0xFF4A4D57);

        int textX = panelX + 16;
        int textY = panelY + 18;
        context.drawText(textRenderer, title, textX, textY, 0xFFE9EEF4, false);
        context.drawText(textRenderer, Text.translatable("screen.overlay-watermark.tip.1"), textX, textY + 24, 0xFFB9C2CF, false);
        context.drawText(textRenderer, Text.translatable("screen.overlay-watermark.tip.2"), textX, textY + 40, 0xFFB9C2CF, false);
        context.drawText(textRenderer, Text.translatable("screen.overlay-watermark.tip.3"), textX, textY + 56, 0xFFB9C2CF, false);

        int buttonX = panelRight - BUTTON_WIDTH - 16;
        int buttonY = panelBottom - BUTTON_HEIGHT - 14;
        int buttonColor = isInside(mouseX, mouseY, buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT) ? 0xFF335C91 : 0xFF24476F;
        context.fill(buttonX, buttonY, buttonX + BUTTON_WIDTH, buttonY + BUTTON_HEIGHT, buttonColor);
        context.drawBorder(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT, 0xFF8AB4F8);
        int buttonTextX = buttonX + (BUTTON_WIDTH - textRenderer.getWidth("Done")) / 2;
        int buttonTextY = buttonY + (BUTTON_HEIGHT - textRenderer.fontHeight) / 2;
        context.drawText(textRenderer, Text.literal("Done"), buttonTextX, buttonTextY, 0xFFFFFFFF, false);
    }

    private boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}
