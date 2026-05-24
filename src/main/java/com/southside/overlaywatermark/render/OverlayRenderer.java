package com.southside.overlaywatermark.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.southside.overlaywatermark.overlay.ImageOverlay;
import com.southside.overlaywatermark.overlay.OverlayManager;
import com.southside.overlaywatermark.ui.OverlayUiRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

public class OverlayRenderer implements HudRenderCallback {
    private final OverlayManager manager;
    private long lastMovementNanos = -1L;

    public OverlayRenderer(OverlayManager manager) {
        this.manager = manager;
    }

    @Override
    public void onHudRender(DrawContext drawContext, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden) {
            return;
        }

        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();

        if (!manager.isPaused()) {
            long now = System.nanoTime();
            if (lastMovementNanos > 0) {
                double deltaMs = Math.max(1.0, Math.min(200.0, (now - lastMovementNanos) / 1_000_000.0));
                manager.tickMovement(screenWidth, screenHeight, deltaMs);
            }
            lastMovementNanos = now;
        }

        if (manager.isPickingWaypoints()) {
            OverlayUiRenderer.renderWaypointPicker(drawContext, manager, screenWidth, screenHeight);
            return;
        }
        if (manager.isCapturingKey()) {
            OverlayUiRenderer.renderKeyCaptureOverlay(drawContext, screenWidth, screenHeight);
            return;
        }

        for (ImageOverlay overlay : manager.getOverlays()) {
            boolean hidden = !overlay.isVisible();
            if (!hidden || manager.isInteracting()) {
                overlay.updateFromScreenSize(screenWidth, screenHeight);
                registerTexturesIfNeeded(client, overlay);
                int frameIndex = overlay.getCurrentFrameIndex();
                Identifier textureId = getTextureId(overlay, frameIndex);
                if (hidden) {
                    RenderSystem.setShaderColor(1f, 1f, 1f, 0.3f);
                }
                renderTexture(drawContext, textureId, overlay.getX(), overlay.getY(), overlay.getDisplayWidth(), overlay.getDisplayHeight());
                if (hidden) {
                    RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                }
                if (client.currentScreen != null && overlay == manager.getSelectedOverlay()) {
                    renderSelectionBorder(drawContext, overlay);
                }
            }
        }
    }

    private void registerTexturesIfNeeded(MinecraftClient client, ImageOverlay overlay) {
        if (!overlay.needsTextureRegistration()) {
            return;
        }
        for (int index = 0; index < overlay.getTotalFrames(); index++) {
            NativeImageBackedTexture texture = overlay.getFrame(index);
            client.getTextureManager().registerTexture(getTextureId(overlay, index), texture);
        }
        overlay.markTexturesRegistered();
    }

    private Identifier getTextureId(ImageOverlay overlay, int frameIndex) {
        return Identifier.of("overlay-watermark", "overlay_" + Integer.toHexString(System.identityHashCode(overlay)) + "_" + frameIndex);
    }

    private void renderTexture(DrawContext drawContext, Identifier textureId, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        RenderSystem.setShaderTexture(0, textureId);
        Matrix4f matrix = drawContext.getMatrices().peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder bufferBuilder = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        bufferBuilder.vertex(matrix, x, y, 0.0F).texture(0.0F, 0.0F).color(0xFFFFFFFF);
        bufferBuilder.vertex(matrix, x, y + height, 0.0F).texture(0.0F, 1.0F).color(0xFFFFFFFF);
        bufferBuilder.vertex(matrix, x + width, y + height, 0.0F).texture(1.0F, 1.0F).color(0xFFFFFFFF);
        bufferBuilder.vertex(matrix, x + width, y, 0.0F).texture(1.0F, 0.0F).color(0xFFFFFFFF);
        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        RenderSystem.disableBlend();
    }

    private void renderSelectionBorder(DrawContext drawContext, ImageOverlay overlay) {
        int x = overlay.getX();
        int y = overlay.getY();
        int width = overlay.getDisplayWidth();
        int height = overlay.getDisplayHeight();

        drawContext.fill(x, y, x + width, y + height, 0x22FFFFFF);

        int borderColor = 0xFFE0E0E0;
        drawContext.fill(x - 1, y - 1, x + width + 1, y + 1, borderColor);
        drawContext.fill(x - 1, y + height - 1, x + width + 1, y + height + 1, borderColor);
        drawContext.fill(x - 1, y, x + 1, y + height, borderColor);
        drawContext.fill(x + width - 1, y, x + width + 1, y + height, borderColor);

        int cornerSize = 6;
        int accentColor = 0xFF00D4FF;
        drawCorner(drawContext, x - 1, y - 1, cornerSize, accentColor);
        drawCorner(drawContext, x + width + 1 - cornerSize, y - 1, cornerSize, accentColor);
        drawCorner(drawContext, x - 1, y + height + 1 - cornerSize, cornerSize, accentColor);
        drawCorner(drawContext, x + width + 1 - cornerSize, y + height + 1 - cornerSize, cornerSize, accentColor);
    }

    private void drawCorner(DrawContext drawContext, int x, int y, int size, int color) {
        drawContext.fill(x, y, x + size, y + 2, color);
        drawContext.fill(x, y, x + 2, y + size, color);
    }
}
