package com.southside.overlaywatermark.overlay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.southside.overlaywatermark.gif.GifDecoder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public class OverlayManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path configDir = FabricLoader.getInstance().getConfigDir().resolve("overlay-watermark");
    private final Path imagesDir;
    private final Path configFile;
    private final List<ImageOverlay> overlays = new CopyOnWriteArrayList<>();
    private ImageOverlay selectedOverlay;
    private boolean manageMode;
    private boolean interacting;
    private boolean paused;
    private boolean pickingWaypoints;
    private ImageOverlay waypointTarget;
    private final List<ImageOverlay.Waypoint> pendingWaypoints = new ArrayList<>();
    private boolean capturingKey;
    private ImageOverlay keyCaptureTarget;

    public OverlayManager() {
        imagesDir = configDir.resolve("images");
        configFile = configDir.resolve("overlays.json");
        try {
            Files.createDirectories(imagesDir);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    public void loadSavedOverlays() {
        if (!Files.exists(configFile)) {
            return;
        }
        try (var reader = Files.newBufferedReader(configFile)) {
            Type listType = new TypeToken<List<SavedOverlay>>() {
            }.getType();
            List<SavedOverlay> savedOverlays = GSON.fromJson(reader, listType);
            if (savedOverlays == null) {
                return;
            }
            for (SavedOverlay savedOverlay : savedOverlays) {
                Path imagePath = imagesDir.resolve(savedOverlay.fileName);
                if (!Files.exists(imagePath)) {
                    continue;
                }
                try {
                    GifDecoder.LoadResult result = GifDecoder.loadImage(imagePath.toString());
                    ImageOverlay overlay = new ImageOverlay(
                        savedOverlay.fileName,
                        savedOverlay.fileName,
                        result.frames(),
                        result.delays(),
                        result.width(),
                        result.height()
                    );
                    List<ImageOverlay.Waypoint> waypoints = new ArrayList<>();
                    if (savedOverlay.waypoints != null) {
                        for (SavedWaypoint savedWaypoint : savedOverlay.waypoints) {
                            waypoints.add(new ImageOverlay.Waypoint(savedWaypoint.xf, savedWaypoint.yf));
                        }
                    }
                    overlay.setSavedState(
                        savedOverlay.xFraction,
                        savedOverlay.yFraction,
                        savedOverlay.scale,
                        MovementMode.valueOf(savedOverlay.movementMode != null ? savedOverlay.movementMode : "NONE"),
                        waypoints,
                        savedOverlay.currentWaypointIndex,
                        savedOverlay.randDX,
                        savedOverlay.randDY
                    );
                    overlay.setVisible(savedOverlay.visible);
                    overlay.setBoundKeyCode(savedOverlay.boundKeyCode);
                    overlays.add(overlay);
                } catch (Exception exception) {
                    exception.printStackTrace();
                }
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public void saveOverlays() {
        List<SavedOverlay> savedOverlays = new ArrayList<>();
        for (ImageOverlay overlay : overlays) {
            List<SavedWaypoint> savedWaypoints = new ArrayList<>();
            for (ImageOverlay.Waypoint waypoint : overlay.getWaypoints()) {
                savedWaypoints.add(new SavedWaypoint(waypoint.xFraction(), waypoint.yFraction()));
            }
            savedOverlays.add(new SavedOverlay(
                overlay.getBackupFileName(),
                overlay.getXFraction(),
                overlay.getYFraction(),
                overlay.getScale(),
                overlay.getMovementMode().name(),
                savedWaypoints,
                overlay.getCurrentWaypointIndex(),
                overlay.getRandMoveDX(),
                overlay.getRandMoveDY(),
                overlay.isVisible(),
                overlay.getBoundKeyCode()
            ));
        }
        try (var writer = Files.newBufferedWriter(configFile)) {
            GSON.toJson(savedOverlays, writer);
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public String copyImageToBackup(String sourcePath) throws IOException {
        Path source = Paths.get(sourcePath);
        String name = source.getFileName().toString();
        int dotIndex = name.lastIndexOf('.');
        String extension = dotIndex >= 0 ? name.substring(dotIndex) : "";
        String backupName = UUID.randomUUID().toString().substring(0, 8) + extension;
        Files.copy(source, imagesDir.resolve(backupName), StandardCopyOption.REPLACE_EXISTING);
        return backupName;
    }

    public Path getImagesDir() {
        return imagesDir;
    }

    public void addOverlay(ImageOverlay overlay) {
        overlays.add(overlay);
        saveOverlays();
    }

    public void removeOverlay(ImageOverlay overlay) {
        overlays.remove(overlay);
        overlay.close();
        if (selectedOverlay == overlay) {
            selectedOverlay = null;
        }
        saveOverlays();
    }

    public void syncFractions(int screenWidth, int screenHeight) {
        for (ImageOverlay overlay : overlays) {
            overlay.syncFractionsFromPixels(screenWidth, screenHeight);
        }
        saveOverlays();
    }

    public void tickMovement(int screenWidth, int screenHeight, double deltaMs) {
        for (ImageOverlay overlay : overlays) {
            overlay.tickMovement(screenWidth, screenHeight, deltaMs);
        }
    }

    public List<ImageOverlay> getOverlays() {
        return overlays;
    }

    public ImageOverlay getSelectedOverlay() {
        return selectedOverlay;
    }

    public void setSelectedOverlay(ImageOverlay selectedOverlay) {
        this.selectedOverlay = selectedOverlay;
    }

    public boolean isManageMode() {
        return manageMode;
    }

    public void setManageMode(boolean manageMode) {
        this.manageMode = manageMode;
        if (!manageMode) {
            interacting = false;
            selectedOverlay = null;
        }
    }

    public boolean isInteracting() {
        return interacting;
    }

    public void setInteracting(boolean interacting) {
        this.interacting = interacting;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean isPickingWaypoints() {
        return pickingWaypoints;
    }

    public ImageOverlay getWaypointTarget() {
        return waypointTarget;
    }

    public List<ImageOverlay.Waypoint> getPendingWaypoints() {
        return pendingWaypoints;
    }

    public boolean isCapturingKey() {
        return capturingKey;
    }

    public boolean isManagingOverlay() {
        return manageMode || interacting || pickingWaypoints || capturingKey;
    }

    public void startWaypointPicking(ImageOverlay target) {
        pickingWaypoints = true;
        waypointTarget = target;
        pendingWaypoints.clear();
    }

    public void addWaypoint(double xFraction, double yFraction) {
        if (pendingWaypoints.size() < 7) {
            pendingWaypoints.add(new ImageOverlay.Waypoint(xFraction, yFraction));
        }
    }

    public void removeLastWaypoint() {
        if (!pendingWaypoints.isEmpty()) {
            pendingWaypoints.remove(pendingWaypoints.size() - 1);
        }
    }

    public void confirmWaypoints(int screenWidth, int screenHeight) {
        if (waypointTarget == null || pendingWaypoints.isEmpty()) {
            cancelWaypoints();
            return;
        }
        waypointTarget.getWaypoints().clear();
        waypointTarget.getWaypoints().addAll(pendingWaypoints);
        waypointTarget.setMovementMode(MovementMode.WAYPOINT);
        ImageOverlay.Waypoint first = pendingWaypoints.get(0);
        waypointTarget.setSavedState(
            first.xFraction(),
            first.yFraction(),
            waypointTarget.getScale(),
            MovementMode.WAYPOINT,
            new ArrayList<>(pendingWaypoints),
            0,
            waypointTarget.getRandMoveDX(),
            waypointTarget.getRandMoveDY()
        );
        waypointTarget.updateFromScreenSize(screenWidth, screenHeight);
        pendingWaypoints.clear();
        pickingWaypoints = false;
        waypointTarget = null;
        saveOverlays();
    }

    public void cancelWaypoints() {
        pendingWaypoints.clear();
        pickingWaypoints = false;
        waypointTarget = null;
    }

    public void startKeyCapture(ImageOverlay target) {
        capturingKey = true;
        keyCaptureTarget = target;
    }

    public void stopKeyCapture() {
        capturingKey = false;
        keyCaptureTarget = null;
    }

    public void setCapturedKey(int keyCode) {
        if (keyCaptureTarget != null) {
            keyCaptureTarget.setBoundKeyCode(keyCode);
            saveOverlays();
        }
    }

    public ImageOverlay getOverlayAt(int mouseX, int mouseY) {
        if (!manageMode && !interacting && !pickingWaypoints && !capturingKey) {
            return null;
        }
        for (int index = overlays.size() - 1; index >= 0; index--) {
            ImageOverlay overlay = overlays.get(index);
            if (overlay.containsPoint(mouseX, mouseY) && (overlay.isVisible() || interacting)) {
                return overlay;
            }
        }
        return null;
    }

    public ImageOverlay getOverlayAtCorner(int mouseX, int mouseY, int cornerSize) {
        if (!manageMode && !interacting && !pickingWaypoints && !capturingKey) {
            return null;
        }
        for (int index = overlays.size() - 1; index >= 0; index--) {
            ImageOverlay overlay = overlays.get(index);
            if (overlay.isOverCorner(mouseX, mouseY, cornerSize) && (overlay.isVisible() || interacting)) {
                return overlay;
            }
        }
        return null;
    }

    static class SavedOverlay {
        String fileName;
        double xFraction;
        double yFraction;
        float scale;
        String movementMode;
        List<SavedWaypoint> waypoints;
        int currentWaypointIndex;
        double randDX;
        double randDY;
        boolean visible = true;
        int boundKeyCode;

        SavedOverlay(String fileName, double xFraction, double yFraction, float scale, String movementMode,
                     List<SavedWaypoint> waypoints, int currentWaypointIndex, double randDX, double randDY,
                     boolean visible, int boundKeyCode) {
            this.fileName = fileName;
            this.xFraction = xFraction;
            this.yFraction = yFraction;
            this.scale = scale;
            this.movementMode = movementMode;
            this.waypoints = waypoints;
            this.currentWaypointIndex = currentWaypointIndex;
            this.randDX = randDX;
            this.randDY = randDY;
            this.visible = visible;
            this.boundKeyCode = boundKeyCode;
        }
    }

    static class SavedWaypoint {
        double xf;
        double yf;

        SavedWaypoint(double xf, double yf) {
            this.xf = xf;
            this.yf = yf;
        }
    }
}
