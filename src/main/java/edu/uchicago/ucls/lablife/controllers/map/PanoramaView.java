package edu.uchicago.ucls.lablife.controllers.map;

import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;

public class PanoramaView {

    private static final double SPHERE_RADIUS = 500;
    private static final int    SPHERE_DIVISIONS = 64;
    private static final double DEFAULT_FOV = 75;
    private static final double MIN_FOV = 30;
    private static final double MAX_FOV = 110;
    private static final double PITCH_LIMIT = 89;
    private static final double DRAG_SENSITIVITY = 0.25;
    private static final double SCROLL_SENSITIVITY = 0.05;

    private final Rotate yaw   = new Rotate(0, Rotate.Y_AXIS);
    private final Rotate pitch = new Rotate(0, Rotate.X_AXIS);
    private final PerspectiveCamera camera = new PerspectiveCamera(true);

    private double dragAnchorX;
    private double dragAnchorY;
    private double yawAnchor;
    private double pitchAnchor;

    public SubScene build(Image panorama, double width, double height) {
        PhongMaterial material = new PhongMaterial();
        material.setDiffuseMap(panorama);
        material.setDiffuseColor(Color.WHITE);

        Sphere sphere = new Sphere(SPHERE_RADIUS, SPHERE_DIVISIONS);
        sphere.setMaterial(material);
        sphere.setScaleX(-1); // flip so the texture lives on the inside

        camera.setFieldOfView(DEFAULT_FOV);
        camera.setNearClip(0.1);
        camera.setFarClip(SPHERE_RADIUS * 4);
        camera.getTransforms().setAll(yaw, pitch);

        Group root = new Group(sphere);
        SubScene subScene = new SubScene(root, width, height, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.BLACK);
        subScene.setCamera(camera);

        attachInteraction(subScene);
        return subScene;
    }

    private void attachInteraction(SubScene subScene) {
        subScene.setOnMousePressed(e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            dragAnchorX  = e.getSceneX();
            dragAnchorY  = e.getSceneY();
            yawAnchor    = yaw.getAngle();
            pitchAnchor  = pitch.getAngle();
        });

        subScene.setOnMouseDragged(e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            double dx = e.getSceneX() - dragAnchorX;
            double dy = e.getSceneY() - dragAnchorY;
            yaw.setAngle(yawAnchor - dx * DRAG_SENSITIVITY);
            double newPitch = pitchAnchor + dy * DRAG_SENSITIVITY;
            pitch.setAngle(clamp(newPitch, -PITCH_LIMIT, PITCH_LIMIT));
        });

        subScene.setOnScroll(e -> {
            double newFov = camera.getFieldOfView() - e.getDeltaY() * SCROLL_SENSITIVITY;
            camera.setFieldOfView(clamp(newFov, MIN_FOV, MAX_FOV));
        });
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
