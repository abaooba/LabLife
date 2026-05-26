package edu.uchicago.ucls.lablife.controllers;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TextHighlighter {

    private static final String HIGHLIGHT =
        "-fx-background-color: #fff59d; -fx-background-radius: 3; ";

    private final List<Label> highlighted = new ArrayList<>();
    private final Map<Label, String> savedStyles = new HashMap<>();

    /** Highlight all Labels whose text contains the query; returns match count. */
    public int highlight(Node root, String query) {
        clear();
        if (query == null || query.isBlank()) return 0;
        walk(root, query.trim().toLowerCase());
        return highlighted.size();
    }

    /** Remove all highlights and restore original styles. */
    public void clear() {
        for (Label lbl : highlighted) {
            lbl.setStyle(savedStyles.get(lbl));
        }
        highlighted.clear();
        savedStyles.clear();
    }

    private void walk(Node node, String query) {
        if (node instanceof Label lbl) {
            String text = lbl.getText();
            if (text != null && !text.isBlank() && text.toLowerCase().contains(query)) {
                String orig = lbl.getStyle() != null ? lbl.getStyle() : "";
                savedStyles.put(lbl, orig);
                lbl.setStyle(HIGHLIGHT + orig);
                highlighted.add(lbl);
            }
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                walk(child, query);
            }
        }
    }
}
