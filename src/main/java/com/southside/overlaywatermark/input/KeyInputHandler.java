package com.southside.overlaywatermark.input;

import com.southside.overlaywatermark.screen.OverlayManagerScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class KeyInputHandler {
    private static KeyBinding openManagerKey;

    private KeyInputHandler() {
    }

    public static void register() {
        openManagerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.overlay-watermark.manage",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_GRAVE_ACCENT,
            "key.category.overlay-watermark"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openManagerKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new OverlayManagerScreen());
                }
            }
        });
    }
}
