package com.southside.overlaywatermark.ui;

import com.southside.overlaywatermark.overlay.OverlayManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public final class OverlayUiRenderer {
    private static final int COLOR_BG_SOLID = 0xFF1E1F22;
    private static final int COLOR_BG_TRANSLUCENT = 0xD01E1F22;
    private static final int COLOR_BORDER = 0xFF3F4046;
    private static final int COLOR_DIVIDER = 0xFF35363A;
    private static final int COLOR_SHADOW = 0x50000000;
    private static final int COLOR_TEXT_MUTED = 0xFF909095;
    private static final int COLOR_TEXT_ACCENT = 0xFFA8C7FA;
    private static final int COLOR_KEYCAP_BG = 0xFF2B2C30;
    private static final int COLOR_KEYCAP_BORDER = 0xFF4F5056;

    private OverlayUiRenderer() {
    }

    public static void renderWaypointPicker(DrawContext context, OverlayManager manager, int screenWidth, int screenHeight) {
        context.fill(0, 0, screenWidth, screenHeight, 0x80101016);

        int barWidth = 255;
        int barHeight = 26;
        int x = (screenWidth - barWidth) / 2;
        int y = screenHeight - 76;
        var textRenderer = MinecraftClient.getInstance().textRenderer;
        int textY = y + (barHeight - textRenderer.fontHeight) / 2;

        drawRect(context, x + 1, y + 1, x + barWidth + 1, y + barHeight + 1, COLOR_SHADOW);
        drawRoundedRect(context, x, y, x + barWidth, y + barHeight, COLOR_BG_TRANSLUCENT, COLOR_BORDER);

        String countText = "Waypoints [" + manager.getPendingWaypoints().size() + "/7]";
        context.drawText(textRenderer, Text.literal(countText), x + 8, textY, COLOR_TEXT_ACCENT, false);
        drawRect(context, x + 88, y + 6, x + 89, y + barHeight - 6, COLOR_DIVIDER);
        context.drawText(textRenderer, Text.literal("L add | R undo | Enter confirm | Esc cancel"), x + 96, textY, COLOR_TEXT_MUTED, false);
    }

    public static void renderKeyCaptureOverlay(DrawContext context, int screenWidth, int screenHeight) {
        context.fill(0, 0, screenWidth, screenHeight, 0x80101016);

        int modalWidth = 176;
        int modalHeight = 68;
        int x = (screenWidth - modalWidth) / 2;
        int y = (screenHeight - modalHeight) / 2;
        var textRenderer = MinecraftClient.getInstance().textRenderer;

        drawRect(context, x + 2, y + 2, x + modalWidth + 2, y + modalHeight + 2, COLOR_SHADOW);
        drawRoundedRect(context, x, y, x + modalWidth, y + modalHeight, COLOR_BG_SOLID, COLOR_BORDER);

        String title = "Press any key";
        int titleX = x + (modalWidth - textRenderer.getWidth(title)) / 2;
        context.drawText(textRenderer, Text.literal(title), titleX, y + 8, COLOR_TEXT_ACCENT, false);

        int capWidth = 44;
        int capHeight = 16;
        int capX = x + (modalWidth - capWidth) / 2;
        int capY = y + 24;
        drawRoundedRect(context, capX, capY, capX + capWidth, capY + capHeight, COLOR_KEYCAP_BG, COLOR_KEYCAP_BORDER);

        String dots = "...";
        int dotsX = capX + (capWidth - textRenderer.getWidth(dots)) / 2;
        int dotsY = capY + (capHeight - textRenderer.fontHeight) / 2;
        int dotsColor = (System.currentTimeMillis() / 350) % 2 == 0 ? 0x30E3E2E6 : COLOR_TEXT_MUTED;
        context.drawText(textRenderer, Text.literal(dots), dotsX, dotsY, dotsColor, false);

        String footer = "Backspace clear | Esc cancel";
        int footerX = x + (modalWidth - textRenderer.getWidth(footer)) / 2;
        context.drawText(textRenderer, Text.literal(footer), footerX, y + 49, COLOR_TEXT_MUTED, false);
    }

    public static void renderDragScaleHint(DrawContext context, int mouseX, int mouseY, boolean dragging, boolean scaling, int scalePercent) {
        if (!dragging && !scaling) {
            return;
        }

        var textRenderer = MinecraftClient.getInstance().textRenderer;
        String infoText = dragging ? "Moving" : "Scaling (" + scalePercent + "%)";
        int boxWidth = textRenderer.getWidth(infoText) + 8;
        int boxHeight = textRenderer.fontHeight + 6;
        int x = mouseX + 10;
        int y = mouseY + 10;

        drawRoundedRect(context, x, y, x + boxWidth, y + boxHeight, COLOR_BG_TRANSLUCENT, COLOR_BORDER);
        context.drawText(textRenderer, Text.literal(infoText), x + 4, y + 3, COLOR_TEXT_ACCENT, false);
    }

    private static void drawRect(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        context.fill(x1, y1, x2, y2, color);
    }

    private static void drawRoundedRect(DrawContext context, int x1, int y1, int x2, int y2, int backgroundColor, int borderColor) {
        drawRect(context, x1 + 1, y1 + 1, x2 - 1, y2 - 1, backgroundColor);
        drawRect(context, x1 + 1, y1, x2 - 1, y1 + 1, borderColor);
        drawRect(context, x1 + 1, y2 - 1, x2 - 1, y2, borderColor);
        drawRect(context, x1, y1 + 1, x1 + 1, y2 - 1, borderColor);
        drawRect(context, x2 - 1, y1 + 1, x2, y2 - 1, borderColor);
        drawRect(context, x1 + 1, y1 + 1, x2 - 1, y2 - 1, backgroundColor);
    }
}
