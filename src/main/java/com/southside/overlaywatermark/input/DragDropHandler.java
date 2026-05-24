package com.southside.overlaywatermark.input;

import com.southside.overlaywatermark.gif.GifDecoder;
import com.southside.overlaywatermark.overlay.ImageOverlay;
import com.southside.overlaywatermark.overlay.OverlayManager;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFWDropCallbackI;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;

import java.io.File;

public class DragDropHandler implements GLFWDropCallbackI {
    private final OverlayManager overlayManager;
    private final MinecraftClient client;

    public DragDropHandler(OverlayManager overlayManager, MinecraftClient client) {
        this.overlayManager = overlayManager;
        this.client = client;
    }

    @Override
    public void invoke(long window, int count, long names) {
        for (int index = 0; index < count; index++) {
            long namePointer = MemoryUtil.memGetAddress(names + (long) index * Pointer.POINTER_SIZE);
            String filePath = MemoryUtil.memUTF8(namePointer);
            if (filePath == null) {
                continue;
            }
            String lower = filePath.toLowerCase();
            if (!lower.endsWith(".png") && !lower.endsWith(".jpg") && !lower.endsWith(".jpeg") && !lower.endsWith(".gif")) {
                continue;
            }
            client.execute(() -> {
                try {
                    String backupName = overlayManager.copyImageToBackup(filePath);
                    String backupPath = overlayManager.getImagesDir().resolve(backupName).toString();
                    GifDecoder.LoadResult result = GifDecoder.loadImage(backupPath);
                    ImageOverlay overlay = new ImageOverlay(
                        backupName,
                        new File(filePath).getName(),
                        result.frames(),
                        result.delays(),
                        result.width(),
                        result.height()
                    );
                    overlayManager.addOverlay(overlay);
                } catch (Exception exception) {
                    exception.printStackTrace();
                }
            });
        }
    }
}
