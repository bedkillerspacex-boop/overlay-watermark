package com.southside.overlaywatermark.gif;

import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class GifDecoder {
    private GifDecoder() {
    }

    public static LoadResult loadImage(String filePath) throws Exception {
        String lower = filePath.toLowerCase();
        return lower.endsWith(".gif") ? loadGif(filePath) : loadStatic(filePath);
    }

    private static LoadResult loadStatic(String filePath) throws Exception {
        try (FileInputStream inputStream = new FileInputStream(filePath)) {
            BufferedImage bufferedImage = ImageIO.read(inputStream);
            if (bufferedImage == null) {
                throw new IOException("Failed to read image: " + filePath);
            }
            NativeImageBackedTexture texture = new NativeImageBackedTexture(bufferedImageToNativeImage(bufferedImage));
            List<NativeImageBackedTexture> frames = new ArrayList<>();
            frames.add(texture);
            List<Integer> delays = new ArrayList<>();
            delays.add(0);
            return new LoadResult(frames, delays, bufferedImage.getWidth(), bufferedImage.getHeight());
        }
    }

    private static LoadResult loadGif(String filePath) throws Exception {
        ImageReader reader = ImageIO.getImageReadersByFormatName("gif").next();
        List<NativeImageBackedTexture> textures = new ArrayList<>();
        List<Integer> delays = new ArrayList<>();
        int canvasWidth = 0;
        int canvasHeight = 0;

        try (FileInputStream inputStream = new FileInputStream(filePath);
             ImageInputStream imageInputStream = ImageIO.createImageInputStream(inputStream)) {
            reader.setInput(imageInputStream);
            int frameCount = reader.getNumImages(true);
            for (int index = 0; index < frameCount; index++) {
                BufferedImage rawFrame = reader.read(index);
                IIOMetadata metadata = reader.getImageMetadata(index);
                if (index == 0) {
                    canvasWidth = rawFrame.getWidth();
                    canvasHeight = rawFrame.getHeight();
                }
                BufferedImage frame = new BufferedImage(canvasWidth, canvasHeight, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = frame.createGraphics();
                graphics.drawImage(rawFrame, getImageLeft(metadata), getImageTop(metadata), null);
                graphics.dispose();
                textures.add(new NativeImageBackedTexture(bufferedImageToNativeImage(frame)));
                delays.add(getFrameDelay(metadata));
            }
        } finally {
            reader.dispose();
        }

        if (textures.isEmpty()) {
            throw new IOException("GIF has no frames: " + filePath);
        }
        return new LoadResult(textures, delays, canvasWidth, canvasHeight);
    }

    private static NativeImage bufferedImageToNativeImage(BufferedImage image) throws IOException {
        BufferedImage argbImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = argbImage.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(argbImage, "png", outputStream);
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(outputStream.toByteArray())) {
            return NativeImage.read(inputStream);
        }
    }

    private static int getImageLeft(IIOMetadata metadata) {
        try {
            IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(metadata.getNativeMetadataFormatName());
            IIOMetadataNode descriptor = getNode(root, "ImageDescriptor");
            if (descriptor != null && descriptor.getAttribute("imageLeftPosition") != null) {
                return Integer.parseInt(descriptor.getAttribute("imageLeftPosition"));
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private static int getImageTop(IIOMetadata metadata) {
        try {
            IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(metadata.getNativeMetadataFormatName());
            IIOMetadataNode descriptor = getNode(root, "ImageDescriptor");
            if (descriptor != null && descriptor.getAttribute("imageTopPosition") != null) {
                return Integer.parseInt(descriptor.getAttribute("imageTopPosition"));
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private static int getFrameDelay(IIOMetadata metadata) {
        try {
            IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(metadata.getNativeMetadataFormatName());
            IIOMetadataNode control = getNode(root, "GraphicControlExtension");
            if (control != null) {
                String delayTime = control.getAttribute("delayTime");
                if (delayTime != null) {
                    return Math.max(Integer.parseInt(delayTime) * 10, 20);
                }
            }
        } catch (Exception ignored) {
        }
        return 100;
    }

    private static IIOMetadataNode getNode(IIOMetadataNode root, String nodeName) {
        for (int index = 0; index < root.getLength(); index++) {
            if (root.item(index).getNodeName().equalsIgnoreCase(nodeName)) {
                return (IIOMetadataNode) root.item(index);
            }
        }
        for (int index = 0; index < root.getLength(); index++) {
            IIOMetadataNode child = getNode((IIOMetadataNode) root.item(index), nodeName);
            if (child != null) {
                return child;
            }
        }
        return null;
    }

    public record LoadResult(List<NativeImageBackedTexture> frames, List<Integer> delays, int width, int height) {
    }
}
