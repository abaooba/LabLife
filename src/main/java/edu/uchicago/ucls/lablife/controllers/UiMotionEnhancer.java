package edu.uchicago.ucls.lablife.controllers;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.util.Duration;

public final class UiMotionEnhancer {

    private static final String TAG_KEY = "uiMotionWired";

    private UiMotionEnhancer() {}

    public static void enhanceScene(Scene scene) {
        if (scene == null) return;
        attachStylesheet(scene);
        Parent root = scene.getRoot();
        if (root != null) {
            wireTree(root);
            root.addEventFilter(MouseEvent.MOUSE_ENTERED_TARGET, e -> wireNode(e.getPickResult().getIntersectedNode()));
        }
    }

    private static void attachStylesheet(Scene scene) {
        String css = UiMotionEnhancer.class.getResource("/edu/uchicago/ucls/lablife/styles/ui-theme.css").toExternalForm();
        if (!scene.getStylesheets().contains(css)) {
            scene.getStylesheets().add(css);
        }
    }

    private static void wireTree(Parent parent) {
        wireNode(parent);
        for (Node child : parent.getChildrenUnmodifiable()) {
            wireNode(child);
            if (child instanceof Parent p) wireTree(p);
        }
    }

    private static void wireNode(Node node) {
        if (node == null) return;
        if (Boolean.TRUE.equals(node.getProperties().get(TAG_KEY))) return;

        if (node instanceof Button btn) {
            wireButton(btn);
            node.getProperties().put(TAG_KEY, true);
            return;
        }
        if (node instanceof Region region && region.getStyleClass().contains("motion-card")) {
            wireCard(region);
            node.getProperties().put(TAG_KEY, true);
        }
    }

    private static void wireButton(Button button) {
        button.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> animateTo(button, 1.04, 0.96, 120));
        button.addEventHandler(MouseEvent.MOUSE_EXITED, e -> animateTo(button, 1.0, 1.0, 120));
    }

    private static void wireCard(Region card) {
        card.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> animateTo(card, 1.01, 0.98, 140));
        card.addEventHandler(MouseEvent.MOUSE_EXITED, e -> animateTo(card, 1.0, 1.0, 140));
    }

    private static void animateTo(Node node, double scale, double opacity, int millis) {
        ScaleTransition st = new ScaleTransition(Duration.millis(millis), node);
        st.setToX(scale);
        st.setToY(scale);
        st.play();

        FadeTransition ft = new FadeTransition(Duration.millis(millis), node);
        ft.setToValue(opacity);
        ft.play();
    }
}
