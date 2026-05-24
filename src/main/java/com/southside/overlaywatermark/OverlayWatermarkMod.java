package com.southside.overlaywatermark;

import com.southside.overlaywatermark.input.DragDropHandler;
import com.southside.overlaywatermark.input.KeyInputHandler;
import com.southside.overlaywatermark.input.OverlayInteractionHandler;
import com.southside.overlaywatermark.overlay.OverlayManager;
import com.southside.overlaywatermark.render.OverlayRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.lwjgl.glfw.GLFW;

public class OverlayWatermarkMod implements ClientModInitializer {
    public static final String MOD_ID = "overlay-watermark";

    private static OverlayManager overlayManager;

    @Override
    public void onInitializeClient() {
        overlayManager = new OverlayManager();
        KeyInputHandler.register();

        OverlayRenderer overlayRenderer = new OverlayRenderer(overlayManager);
        OverlayInteractionHandler overlayInteractionHandler = new OverlayInteractionHandler(overlayManager);
        overlayInteractionHandler.register();
        HudRenderCallback.EVENT.register(overlayRenderer);

        final boolean[] overlayLoaded = {false};
        final boolean[] dropRegistered = {false};

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getWindow() == null) {
                return;
            }
            if (!overlayLoaded[0]) {
                overlayManager.loadSavedOverlays();
                overlayLoaded[0] = true;
            }
            if (!dropRegistered[0]) {
                GLFW.glfwSetDropCallback(client.getWindow().getHandle(), new DragDropHandler(overlayManager, client));
                dropRegistered[0] = true;
            }

            long windowHandle = client.getWindow().getHandle();
            handleOverlayKeyBindings(client, windowHandle);
            if (overlayManager.isCapturingKey()) {
                int key = getPressedKey(windowHandle);
                if (key >= 0) {
                    overlayManager.setCapturedKey(key);
                    overlayManager.stopKeyCapture();
                }
            }
        });
    }

    public static OverlayManager getOverlayManager() {
        return overlayManager;
    }

    private static void handleOverlayKeyBindings(net.minecraft.client.MinecraftClient client, long windowHandle) {
        boolean allowToggle = client.currentScreen == null
            && !overlayManager.isPickingWaypoints()
            && !overlayManager.isCapturingKey();
        for (var overlay : overlayManager.getOverlays()) {
            int keyCode = overlay.getBoundKeyCode();
            if (keyCode == -1) {
                continue;
            }
            boolean pressed = GLFW.glfwGetKey(windowHandle, keyCode) == GLFW.GLFW_PRESS;
            if (allowToggle && pressed && !overlay.getKeyWasDown()) {
                overlay.toggleVisible();
            }
            overlay.setKeyWasDown(pressed);
        }
    }

    private static int getPressedKey(long windowHandle) {
        for (int key = 65; key <= 90; key++) {
            if (GLFW.glfwGetKey(windowHandle, key) == GLFW.GLFW_PRESS) {
                return key;
            }
        }
        for (int key = 290; key <= 301; key++) {
            if (GLFW.glfwGetKey(windowHandle, key) == GLFW.GLFW_PRESS) {
                return key;
            }
        }
        if (GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS) {
            return GLFW.GLFW_KEY_SPACE;
        }
        if (GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_TAB) == GLFW.GLFW_PRESS) {
            return GLFW.GLFW_KEY_TAB;
        }
        for (int key = 48; key <= 57; key++) {
            if (GLFW.glfwGetKey(windowHandle, key) == GLFW.GLFW_PRESS) {
                return key;
            }
        }
        return -1;
    }
}
