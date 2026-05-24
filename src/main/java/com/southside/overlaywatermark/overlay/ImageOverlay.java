package com.southside.overlaywatermark.overlay;

import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.math.MathHelper;

import java.io.Closeable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ImageOverlay implements Closeable {
    private static final Random RANDOM = new Random();
    private static final double MOVE_SPEED = 3.0;

    private final String backupFileName;
    private final String originalFileName;
    private final boolean animated;
    private final List<NativeImageBackedTexture> frames;
    private final List<Integer> frameDelays;
    private final int totalFrames;
    private final int originalWidth;
    private final int originalHeight;

    private double xFraction = 0.1;
    private double yFraction = 0.1;
    private float scale = 1.0f;
    private boolean dragging;
    private int dragOffsetX;
    private int dragOffsetY;
    private boolean resizing;
    private int cachedScreenWidth;
    private int cachedScreenHeight;
    private int cachedX;
    private int cachedY;
    private int cachedDisplayWidth;
    private int cachedDisplayHeight;
    private boolean needsTextureRegistration = true;
    private int currentFrameIndex;
    private long frameStartMs;
    private int animationLoops;

    private MovementMode movementMode = MovementMode.NONE;
    private boolean visible = true;
    private int boundKeyCode = -1;
    private final List<Waypoint> waypoints = new ArrayList<>();
    private int currentWaypointIndex;
    private double randMoveDX;
    private double randMoveDY;
    private double moveAccX;
    private double moveAccY;
    private long waypointStaticUntil;
    private boolean keyWasDown;

    public ImageOverlay(String backupFileName, String originalFileName,
                        List<NativeImageBackedTexture> frames, List<Integer> frameDelays,
                        int originalWidth, int originalHeight) {
        this.backupFileName = backupFileName;
        this.originalFileName = originalFileName;
        this.frames = frames;
        this.frameDelays = frameDelays;
        this.totalFrames = frames.size();
        this.animated = totalFrames > 1;
        this.originalWidth = originalWidth;
        this.originalHeight = originalHeight;
        this.frameStartMs = System.currentTimeMillis();
        randomizeMoveDirection();
    }

    public void setSavedState(double xFraction, double yFraction, float scale,
                              MovementMode mode, List<Waypoint> savedWaypoints, int waypointIndex,
                              double moveX, double moveY) {
        this.xFraction = MathHelper.clamp(xFraction, 0, 1);
        this.yFraction = MathHelper.clamp(yFraction, 0, 1);
        this.scale = MathHelper.clamp(scale, 0.1f, 10.0f);
        this.movementMode = mode;
        this.waypoints.clear();
        if (savedWaypoints != null) {
            this.waypoints.addAll(savedWaypoints);
        }
        this.currentWaypointIndex = waypointIndex;
        this.randMoveDX = moveX;
        this.randMoveDY = moveY;
        if (randMoveDX == 0 && randMoveDY == 0) {
            randomizeMoveDirection();
        }
        this.cachedScreenWidth = 0;
        this.cachedScreenHeight = 0;
        if (mode == MovementMode.WAYPOINT) {
            waypointStaticUntil = System.currentTimeMillis() + 2000;
        }
    }

    public double getXFraction() {
        return xFraction;
    }

    public double getYFraction() {
        return yFraction;
    }

    public float getScale() {
        return scale;
    }

    public int getOriginalWidth() {
        return originalWidth;
    }

    public int getOriginalHeight() {
        return originalHeight;
    }

    public MovementMode getMovementMode() {
        return movementMode;
    }

    public void setMovementMode(MovementMode movementMode) {
        this.movementMode = movementMode;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public void toggleVisible() {
        visible = !visible;
    }

    public int getBoundKeyCode() {
        return boundKeyCode;
    }

    public void setBoundKeyCode(int boundKeyCode) {
        this.boundKeyCode = boundKeyCode;
    }

    public boolean getKeyWasDown() {
        return keyWasDown;
    }

    public void setKeyWasDown(boolean keyWasDown) {
        this.keyWasDown = keyWasDown;
    }

    public List<Waypoint> getWaypoints() {
        return waypoints;
    }

    public int getCurrentWaypointIndex() {
        return currentWaypointIndex;
    }

    public double getRandMoveDX() {
        return randMoveDX;
    }

    public double getRandMoveDY() {
        return randMoveDY;
    }

    public void updateFromScreenSize(int screenWidth, int screenHeight) {
        if (screenWidth != cachedScreenWidth || screenHeight != cachedScreenHeight) {
            cachedScreenWidth = screenWidth;
            cachedScreenHeight = screenHeight;
            cachedX = (int) (xFraction * screenWidth);
            cachedY = (int) (yFraction * screenHeight);
            cachedDisplayWidth = (int) (originalWidth * scale);
            cachedDisplayHeight = (int) (originalHeight * scale);
        }
    }

    public void syncFractionsFromPixels(int screenWidth, int screenHeight) {
        xFraction = MathHelper.clamp((double) cachedX / Math.max(1, screenWidth), 0, 1);
        yFraction = MathHelper.clamp((double) cachedY / Math.max(1, screenHeight), 0, 1);
    }

    public int getX() {
        return cachedX;
    }

    public int getY() {
        return cachedY;
    }

    public int getDisplayWidth() {
        return cachedDisplayWidth;
    }

    public int getDisplayHeight() {
        return cachedDisplayHeight;
    }

    public void setScale(float scale) {
        this.scale = MathHelper.clamp(scale, 0.1f, 10.0f);
        cachedDisplayWidth = (int) (originalWidth * this.scale);
        cachedDisplayHeight = (int) (originalHeight * this.scale);
    }

    public int getTotalFrames() {
        return totalFrames;
    }

    public String getBackupFileName() {
        return backupFileName;
    }

    public NativeImageBackedTexture getFrame(int index) {
        return frames.get(index % Math.max(1, totalFrames));
    }

    public boolean isDragging() {
        return dragging;
    }

    public void startDrag(int mouseX, int mouseY) {
        dragging = true;
        dragOffsetX = mouseX - cachedX;
        dragOffsetY = mouseY - cachedY;
        resizing = false;
    }

    public void stopDrag() {
        dragging = false;
        resizing = false;
    }

    public void dragTo(int mouseX, int mouseY) {
        cachedX = mouseX - dragOffsetX;
        cachedY = mouseY - dragOffsetY;
    }

    public boolean isResizing() {
        return resizing;
    }

    public void startResize() {
        resizing = true;
        dragging = false;
    }

    public void resizeTo(int mouseX) {
        int newWidth = Math.max(20, mouseX - cachedX);
        cachedDisplayWidth = newWidth;
        cachedDisplayHeight = (int) ((double) newWidth / ((double) originalWidth / originalHeight));
        scale = (float) cachedDisplayWidth / originalWidth;
    }

    public boolean containsPoint(int mouseX, int mouseY) {
        return mouseX >= cachedX && mouseX <= cachedX + cachedDisplayWidth
            && mouseY >= cachedY && mouseY <= cachedY + cachedDisplayHeight;
    }

    public boolean isOverCorner(int mouseX, int mouseY, int cornerSize) {
        int half = cornerSize / 2;
        return Math.abs(mouseX - (cachedX + cachedDisplayWidth)) <= half
            && Math.abs(mouseY - (cachedY + cachedDisplayHeight)) <= half;
    }

    public boolean needsTextureRegistration() {
        return needsTextureRegistration;
    }

    public void markTexturesRegistered() {
        needsTextureRegistration = false;
    }

    public int getCurrentFrameIndex() {
        if (!animated) {
            return 0;
        }
        long now = System.currentTimeMillis();
        int delay = getFrameDelayMs(currentFrameIndex);
        if (delay > 0 && now - frameStartMs >= delay) {
            int previousFrame = currentFrameIndex;
            currentFrameIndex = (currentFrameIndex + 1) % totalFrames;
            frameStartMs = now;
            if (currentFrameIndex < previousFrame) {
                animationLoops++;
            }
        }
        return currentFrameIndex;
    }

    public int consumeAnimationLoopCount() {
        int count = animationLoops;
        animationLoops = 0;
        return count;
    }

    public void tickMovement(int screenWidth, int screenHeight, double deltaMs) {
        if (movementMode == MovementMode.NONE || !visible) {
            return;
        }
        int imageWidth = cachedDisplayWidth;
        int imageHeight = cachedDisplayHeight;
        double deltaScale = deltaMs / 50.0;
        switch (movementMode) {
            case WAYPOINT -> {
                if (waypoints.isEmpty()) {
                    return;
                }
                Waypoint waypoint = waypoints.get(currentWaypointIndex);
                cachedX = (int) (waypoint.xFraction() * screenWidth);
                cachedY = (int) (waypoint.yFraction() * screenHeight);
                syncFractionsFromPixels(screenWidth, screenHeight);
                boolean advance = animated
                    ? consumeAnimationLoopCount() > 0
                    : System.currentTimeMillis() >= waypointStaticUntil;
                if (advance) {
                    currentWaypointIndex = (currentWaypointIndex + 1) % waypoints.size();
                    waypointStaticUntil = System.currentTimeMillis() + 2000;
                }
            }
            case RANDOM_MOVE -> {
                moveAccX += randMoveDX * MOVE_SPEED * deltaScale;
                moveAccY += randMoveDY * MOVE_SPEED * deltaScale;
                int stepX = (int) moveAccX;
                int stepY = (int) moveAccY;
                moveAccX -= stepX;
                moveAccY -= stepY;
                cachedX += stepX;
                cachedY += stepY;
                boolean bounced = false;
                if (cachedX < 0) {
                    cachedX = 0;
                    bounced = true;
                }
                if (cachedX + imageWidth > screenWidth) {
                    cachedX = screenWidth - imageWidth;
                    bounced = true;
                }
                if (cachedY < 0) {
                    cachedY = 0;
                    bounced = true;
                }
                if (cachedY + imageHeight > screenHeight) {
                    cachedY = screenHeight - imageHeight;
                    bounced = true;
                }
                if (bounced) {
                    bounceRandom(screenWidth, screenHeight);
                    moveAccX = 0;
                    moveAccY = 0;
                }
                syncFractionsFromPixels(screenWidth, screenHeight);
            }
            case RANDOM_POSITION -> {
                boolean advance = animated
                    ? consumeAnimationLoopCount() > 0
                    : System.currentTimeMillis() >= waypointStaticUntil;
                if (advance) {
                    cachedX = RANDOM.nextInt(Math.max(1, screenWidth - imageWidth));
                    cachedY = RANDOM.nextInt(Math.max(1, screenHeight - imageHeight));
                    waypointStaticUntil = System.currentTimeMillis() + 2000;
                    syncFractionsFromPixels(screenWidth, screenHeight);
                }
            }
            default -> {
            }
        }
    }

    public void generateRandomDirection() {
        randomizeMoveDirection();
    }

    @Override
    public void close() {
        for (NativeImageBackedTexture frame : frames) {
            if (frame != null) {
                frame.close();
            }
        }
    }

    private int getFrameDelayMs(int index) {
        if (index >= 0 && index < frameDelays.size()) {
            int delay = frameDelays.get(index);
            return delay > 10 ? delay : 100;
        }
        return 100;
    }

    private void randomizeMoveDirection() {
        double angle = RANDOM.nextDouble() * Math.PI * 2;
        randMoveDX = Math.cos(angle);
        randMoveDY = Math.sin(angle);
    }

    private void bounceRandom(int screenWidth, int screenHeight) {
        boolean hitLeft = cachedX <= 0;
        boolean hitRight = cachedX + cachedDisplayWidth >= screenWidth;
        boolean hitTop = cachedY <= 0;
        boolean hitBottom = cachedY + cachedDisplayHeight >= screenHeight;

        if (hitLeft || hitRight) {
            randMoveDX = -randMoveDX;
        }
        if (hitTop || hitBottom) {
            randMoveDY = -randMoveDY;
        }

        double angle = Math.atan2(randMoveDY, randMoveDX);
        double deflection = (RANDOM.nextDouble() - 0.5) * Math.PI * 0.67;
        angle += deflection;
        randMoveDX = Math.cos(angle);
        randMoveDY = Math.sin(angle);

        if (hitLeft && randMoveDX < 0) {
            randMoveDX = -randMoveDX;
        }
        if (hitRight && randMoveDX > 0) {
            randMoveDX = -randMoveDX;
        }
        if (hitTop && randMoveDY < 0) {
            randMoveDY = -randMoveDY;
        }
        if (hitBottom && randMoveDY > 0) {
            randMoveDY = -randMoveDY;
        }

        double length = Math.sqrt(randMoveDX * randMoveDX + randMoveDY * randMoveDY);
        if (length > 0) {
            randMoveDX /= length;
            randMoveDY /= length;
        }
    }

    public record Waypoint(double xFraction, double yFraction) {
    }
}
