package com.southside.overlaywatermark.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public class OverlayContextMenu {
    public interface OnItemClickListener {
        void onClick(int index, String name);
    }

    public enum ClickResult {
        NONE,
        ACTIVATED,
        INSIDE_DISMISSED,
        OUTSIDE_DISMISSED
    }

    private static final int MENU_WIDTH = 150;
    private static final int ITEM_HEIGHT = 18;
    private static final int PADDING_TOP = 4;
    private static final int PADDING_BOTTOM = 4;
    private static final int PADDING_LEFT = 6;
    private static final int ICON_SIZE = 8;
    private static final int ICON_TEXT_GAP = 6;
    private static final int DIVIDER_HEIGHT = 5;

    private static final int COLOR_BG = 0xFF1E1F22;
    private static final int COLOR_BORDER = 0xFF3F4046;
    private static final int COLOR_DIVIDER = 0xFF35363A;
    private static final int COLOR_SHADOW = 0x50000000;
    private static final int COLOR_TEXT_NORMAL = 0xFFE3E2E6;
    private static final int COLOR_HOVER_BG_NORMAL = 0xFF2D2F36;
    private static final int COLOR_ICON_NORMAL = 0xFFA8C7FA;
    private static final int COLOR_TEXT_DANGER = 0xFFFFB4AB;
    private static final int COLOR_HOVER_BG_DANGER = 0xFF410E0B;
    private static final int COLOR_ICON_DANGER = 0xFFFFB4AB;

    private static final MenuItem[] ITEMS = {
        new MenuItem("Waypoint movement", false, "W", false),
        new MenuItem("Random movement", false, "M", false),
        new MenuItem("Random position", false, "P", false),
        new MenuItem("Reset movement", false, "R", false),
        new MenuItem("Bind hotkey", false, "K", true),
        new MenuItem("Delete", true, "X", false)
    };

    private final OnItemClickListener clickListener;
    private final int totalHeight;
    private int x;
    private int y;
    private boolean visible;

    public OverlayContextMenu(OnItemClickListener clickListener) {
        this.clickListener = clickListener;
        int currentY = PADDING_TOP;
        for (MenuItem item : ITEMS) {
            if (item.dividerBefore) {
                currentY += DIVIDER_HEIGHT;
            }
            item.relativeY = currentY;
            currentY += ITEM_HEIGHT;
        }
        this.totalHeight = currentY + PADDING_BOTTOM;
    }

    public void render(DrawContext context, int mouseX, int mouseY) {
        if (!visible) {
            return;
        }
        int hoveredIndex = getHoveredItemIndex(mouseX, mouseY);
        drawRect(context, x + 2, y + 2, x + MENU_WIDTH + 2, y + totalHeight + 2, COLOR_SHADOW);
        drawRoundedRect(context, x, y, x + MENU_WIDTH, y + totalHeight, COLOR_BG, COLOR_BORDER);

        var textRenderer = MinecraftClient.getInstance().textRenderer;
        for (int index = 0; index < ITEMS.length; index++) {
            MenuItem item = ITEMS[index];
            int itemY = y + item.relativeY;

            if (item.dividerBefore) {
                int dividerY = itemY - 3;
                drawRect(context, x + 4, dividerY, x + MENU_WIDTH - 4, dividerY + 1, COLOR_DIVIDER);
            }

            if (index == hoveredIndex) {
                int hoverColor = item.danger ? COLOR_HOVER_BG_DANGER : COLOR_HOVER_BG_NORMAL;
                drawRect(context, x + 3, itemY, x + MENU_WIDTH - 3, itemY + ITEM_HEIGHT, hoverColor);
            }

            int textY = itemY + (ITEM_HEIGHT - textRenderer.fontHeight) / 2;
            int iconColor = item.danger ? COLOR_ICON_DANGER : COLOR_ICON_NORMAL;
            int textColor = item.danger ? COLOR_TEXT_DANGER : COLOR_TEXT_NORMAL;

            context.drawText(textRenderer, Text.literal(item.icon), x + PADDING_LEFT, textY, iconColor, false);
            context.drawText(textRenderer, Text.literal(item.text), x + PADDING_LEFT + ICON_SIZE + ICON_TEXT_GAP, textY, textColor, false);
        }
    }

    public ClickResult handleClick(double mouseX, double mouseY, int button) {
        if (!visible) {
            return ClickResult.NONE;
        }
        if (!isMouseOver(mouseX, mouseY)) {
            visible = false;
            return ClickResult.OUTSIDE_DISMISSED;
        }
        if (button != 0) {
            visible = false;
            return ClickResult.INSIDE_DISMISSED;
        }

        int hoveredIndex = getHoveredItemIndex(mouseX, mouseY);
        if (hoveredIndex >= 0) {
            if (clickListener != null) {
                clickListener.onClick(hoveredIndex, ITEMS[hoveredIndex].text);
            }
            visible = false;
            return ClickResult.ACTIVATED;
        }
        return ClickResult.NONE;
    }

    public void show(int x, int y) {
        this.x = x;
        this.y = y;
        visible = true;
    }

    public void dismiss() {
        visible = false;
    }

    public boolean isVisible() {
        return visible;
    }

    private boolean isMouseOver(double mouseX, double mouseY) {
        return visible
            && mouseX >= x
            && mouseX <= x + MENU_WIDTH
            && mouseY >= y
            && mouseY <= y + totalHeight;
    }

    private int getHoveredItemIndex(double mouseX, double mouseY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return -1;
        }
        int relativeY = (int) mouseY - y;
        for (int index = 0; index < ITEMS.length; index++) {
            MenuItem item = ITEMS[index];
            if (relativeY >= item.relativeY && relativeY < item.relativeY + ITEM_HEIGHT) {
                return index;
            }
        }
        return -1;
    }

    private void drawRect(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        context.fill(x1, y1, x2, y2, color);
    }

    private void drawRoundedRect(DrawContext context, int x1, int y1, int x2, int y2, int backgroundColor, int borderColor) {
        drawRect(context, x1 + 1, y1 + 1, x2 - 1, y2 - 1, backgroundColor);
        drawRect(context, x1 + 1, y1, x2 - 1, y1 + 1, borderColor);
        drawRect(context, x1 + 1, y2 - 1, x2 - 1, y2, borderColor);
        drawRect(context, x1, y1 + 1, x1 + 1, y2 - 1, borderColor);
        drawRect(context, x2 - 1, y1 + 1, x2, y2 - 1, borderColor);
        drawRect(context, x1 + 1, y1 + 1, x2 - 1, y2 - 1, backgroundColor);
    }

    private static final class MenuItem {
        private final String text;
        private final boolean danger;
        private final String icon;
        private final boolean dividerBefore;
        private int relativeY;

        private MenuItem(String text, boolean danger, String icon, boolean dividerBefore) {
            this.text = text;
            this.danger = danger;
            this.icon = icon;
            this.dividerBefore = dividerBefore;
        }
    }
}
