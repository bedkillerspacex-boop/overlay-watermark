package com.southside.overlaywatermark.input;

import com.southside.overlaywatermark.overlay.ImageOverlay;
import com.southside.overlaywatermark.overlay.MovementMode;
import com.southside.overlaywatermark.overlay.OverlayManager;
import com.southside.overlaywatermark.screen.OverlayManagerScreen;
import com.southside.overlaywatermark.ui.OverlayContextMenu;
import com.southside.overlaywatermark.ui.OverlayUiRenderer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;

public class OverlayInteractionHandler {
    private static final int CORNER_SIZE = 16;

    private final OverlayManager manager;
    private final OverlayContextMenu popupMenu;
    private ImageOverlay dragTarget;
    private ImageOverlay resizeTarget;
    private ImageOverlay contextMenuTarget;
    private long lastClickTime;
    private ImageOverlay lastClickTarget;
    private boolean chatAutoManage;

    public OverlayInteractionHandler(OverlayManager manager) {
        this.manager = manager;
        this.popupMenu = new OverlayContextMenu((index, name) -> executeMenuItem(index));
    }

    public void register() {
        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof OverlayManagerScreen || screen instanceof ChatScreen)) {
                return;
            }

            if (screen instanceof ChatScreen && !manager.isManageMode()) {
                manager.setManageMode(true);
                chatAutoManage = true;
            }

            manager.setPaused(true);

            ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> {
                if (!manager.isManageMode() && !manager.isPickingWaypoints() && !manager.isCapturingKey()) {
                    return true;
                }
                if (manager.isCapturingKey()) {
                    return true;
                }

                if (manager.isPickingWaypoints()) {
                    if (button == 0) {
                        MinecraftClient minecraftClient = MinecraftClient.getInstance();
                        manager.addWaypoint(
                            mouseX / (double) minecraftClient.getWindow().getScaledWidth(),
                            mouseY / (double) minecraftClient.getWindow().getScaledHeight()
                        );
                        return false;
                    }
                    if (button == 1) {
                        manager.removeLastWaypoint();
                        return false;
                    }
                    return false;
                }

                if (popupMenu.isVisible()) {
                    OverlayContextMenu.ClickResult result = popupMenu.handleClick(mouseX, mouseY, button);
                    if (result == OverlayContextMenu.ClickResult.ACTIVATED || result == OverlayContextMenu.ClickResult.INSIDE_DISMISSED) {
                        manager.setInteracting(false);
                        contextMenuTarget = null;
                        return false;
                    }
                    if (result == OverlayContextMenu.ClickResult.OUTSIDE_DISMISSED) {
                        manager.setInteracting(false);
                        contextMenuTarget = null;
                        return true;
                    }
                }

                if (button == 1) {
                    ImageOverlay overlay = manager.getOverlayAt((int) mouseX, (int) mouseY);
                    if (overlay != null) {
                        openContextMenu(overlay, (int) mouseX, (int) mouseY);
                        return false;
                    }
                    return true;
                }
                if (button != 0) {
                    return true;
                }

                ImageOverlay overlay = manager.getOverlayAtCorner((int) mouseX, (int) mouseY, CORNER_SIZE);
                if (overlay != null) {
                    popupMenu.dismiss();
                    manager.setInteracting(true);
                    contextMenuTarget = null;
                    overlay.startResize();
                    resizeTarget = overlay;
                    manager.setSelectedOverlay(overlay);
                    return false;
                }

                overlay = manager.getOverlayAt((int) mouseX, (int) mouseY);
                if (overlay != null) {
                    popupMenu.dismiss();
                    manager.setInteracting(true);
                    contextMenuTarget = null;
                    long now = System.currentTimeMillis();
                    if (overlay == lastClickTarget && now - lastClickTime < 350) {
                        overlay.toggleVisible();
                        manager.saveOverlays();
                        lastClickTarget = null;
                        return false;
                    }
                    lastClickTarget = overlay;
                    lastClickTime = now;
                    overlay.startDrag((int) mouseX, (int) mouseY);
                    dragTarget = overlay;
                    manager.setSelectedOverlay(overlay);
                    return false;
                }

                manager.setSelectedOverlay(null);
                return true;
            });

            ScreenMouseEvents.afterMouseRelease(screen).register((s, mouseX, mouseY, button) -> {
                if (!manager.isManageMode() && !manager.isPickingWaypoints() && !manager.isCapturingKey()) {
                    return;
                }
                if (dragTarget != null) {
                    dragTarget.stopDrag();
                    dragTarget = null;
                }
                if (resizeTarget != null) {
                    resizeTarget.stopDrag();
                    resizeTarget = null;
                }
                if (!popupMenu.isVisible()) {
                    manager.setInteracting(false);
                }
                syncAndSave(client);
            });

            ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, horizontalAmount, verticalAmount) -> {
                if (!manager.isManageMode() && !manager.isPickingWaypoints() && !manager.isCapturingKey()) {
                    return true;
                }
                if (!manager.isPickingWaypoints() && !manager.isCapturingKey() && !popupMenu.isVisible()) {
                    ImageOverlay overlay = manager.getSelectedOverlay();
                    if (overlay != null && overlay.containsPoint((int) mouseX, (int) mouseY)) {
                        overlay.setScale(overlay.getScale() + (float) (verticalAmount * 0.1));
                        syncAndSave(client);
                        return false;
                    }
                    return true;
                }
                return false;
            });

            ScreenEvents.afterRender(screen).register((s, drawContext, mouseX, mouseY, tickDelta) -> {
                if (!manager.isManageMode() && !manager.isPickingWaypoints() && !manager.isCapturingKey()) {
                    return;
                }
                if (dragTarget != null && dragTarget.isDragging()) {
                    dragTarget.dragTo(mouseX, mouseY);
                }
                if (resizeTarget != null && resizeTarget.isResizing()) {
                    resizeTarget.resizeTo(mouseX);
                }
                if (dragTarget != null || resizeTarget != null) {
                    ImageOverlay active = resizeTarget != null ? resizeTarget : dragTarget;
                    OverlayUiRenderer.renderDragScaleHint(
                        drawContext,
                        mouseX,
                        mouseY,
                        dragTarget != null,
                        resizeTarget != null,
                        active != null ? Math.round(active.getScale() * 100.0f) : 100
                    );
                }
                popupMenu.render(drawContext, mouseX, mouseY);
            });

            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) -> {
                if (key == 256 && manager.isManageMode() && !manager.isPickingWaypoints() && !manager.isCapturingKey() && !popupMenu.isVisible()) {
                    manager.setManageMode(false);
                    manager.setInteracting(false);
                    contextMenuTarget = null;
                    return false;
                }
                if (!manager.isManageMode() && !manager.isPickingWaypoints() && !manager.isCapturingKey()) {
                    return true;
                }
                if (key == 256 && popupMenu.isVisible()) {
                    popupMenu.dismiss();
                    manager.setInteracting(false);
                    contextMenuTarget = null;
                    return false;
                }
                if (manager.isPickingWaypoints()) {
                    if (key == 257) {
                        MinecraftClient minecraftClient = MinecraftClient.getInstance();
                        manager.confirmWaypoints(
                            minecraftClient.getWindow().getScaledWidth(),
                            minecraftClient.getWindow().getScaledHeight()
                        );
                        return false;
                    }
                    if (key == 256) {
                        manager.cancelWaypoints();
                        return false;
                    }
                    return false;
                }
                if (manager.isCapturingKey()) {
                    if (key == 256) {
                        manager.stopKeyCapture();
                        return false;
                    }
                    if (key == 259) {
                        manager.setCapturedKey(-1);
                        manager.stopKeyCapture();
                        return false;
                    }
                    return false;
                }
                return true;
            });

            ScreenEvents.remove(screen).register(s -> {
                if (chatAutoManage) {
                    manager.setManageMode(false);
                    chatAutoManage = false;
                }
                manager.setInteracting(false);
                manager.setPaused(false);
                manager.setSelectedOverlay(null);
                popupMenu.dismiss();
                contextMenuTarget = null;
                if (dragTarget != null) {
                    dragTarget.stopDrag();
                    dragTarget = null;
                }
                if (resizeTarget != null) {
                    resizeTarget.stopDrag();
                    resizeTarget = null;
                }
                if (manager.isPickingWaypoints()) {
                    manager.cancelWaypoints();
                }
                if (manager.isCapturingKey()) {
                    manager.stopKeyCapture();
                }
            });
        });
    }

    private void openContextMenu(ImageOverlay overlay, int mouseX, int mouseY) {
        contextMenuTarget = overlay;
        manager.setSelectedOverlay(overlay);
        manager.setInteracting(true);
        popupMenu.show(mouseX, mouseY);
    }

    private void executeMenuItem(int index) {
        if (contextMenuTarget == null) {
            return;
        }
        switch (index) {
            case 0 -> manager.startWaypointPicking(contextMenuTarget);
            case 1 -> {
                contextMenuTarget.setMovementMode(MovementMode.RANDOM_MOVE);
                contextMenuTarget.generateRandomDirection();
                manager.saveOverlays();
            }
            case 2 -> {
                contextMenuTarget.setMovementMode(MovementMode.RANDOM_POSITION);
                manager.saveOverlays();
            }
            case 3 -> {
                contextMenuTarget.setMovementMode(MovementMode.NONE);
                manager.saveOverlays();
            }
            case 4 -> manager.startKeyCapture(contextMenuTarget);
            case 5 -> manager.removeOverlay(contextMenuTarget);
            default -> {
            }
        }
    }

    private void syncAndSave(MinecraftClient client) {
        if (client.getWindow() != null) {
            manager.syncFractions(client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight());
        }
    }
}
