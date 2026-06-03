package edu.uchicago.ucls.lablife.controllers;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * The "LabLife chatbot" screen. Wires the chat UI to {@link ChatService}, which
 * scrapes the app for context and answers via a local open-source model (or a
 * built-in responder when no model is running). Auth-style: network/model calls
 * run on a worker thread so typing never freezes the UI.
 */
public class ChatbotController implements Initializable {

    @FXML private VBox       messagesBox;
    @FXML private ScrollPane scrollPane;
    @FXML private TextField  tfInput;
    @FXML private Button     btnSend;
    @FXML private Label      lblStatus;

    private final ChatService chat = new ChatService();
    private final List<ChatService.Msg> history = new ArrayList<>();

    private Runnable onBack;

    public void setOnBack(Runnable onBack) { this.onBack = onBack; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        addBotBubble("Hi! I'm the LabLife assistant. Ask me what's due today, what your "
                + "schedule looks like, whether anything's overdue, or how to use a feature "
                + "like the map or grade tracker.");
        Platform.runLater(() -> tfInput.requestFocus());
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }

    @FXML
    private void onSend() {
        String text = tfInput.getText() == null ? "" : tfInput.getText().trim();
        if (text.isEmpty()) return;

        addUserBubble(text);
        tfInput.clear();
        setBusy(true);

        Label thinking = addBotBubble("…");

        Task<String> task = new Task<>() {
            @Override protected String call() {
                return chat.ask(List.copyOf(history), text);
            }
        };
        task.setOnSucceeded(e -> Platform.runLater(() -> {
            String answer = task.getValue();
            thinking.setText(answer);
            history.add(new ChatService.Msg("user", text));
            history.add(new ChatService.Msg("assistant", answer));
            lblStatus.setText(chat.isModelOnline()
                    ? "Powered by " + chat.modelLabel() + " (local)"
                    : "Offline mode — answering from your planner");
            setBusy(false);
            scrollToBottom();
        }));
        task.setOnFailed(e -> Platform.runLater(() -> {
            thinking.setText("Sorry — something went wrong. Please try again.");
            setBusy(false);
            scrollToBottom();
        }));

        new Thread(task, "lablife-chat").start();
    }

    // ── Bubbles ────────────────────────────────────────────────────────────────

    private void addUserBubble(String text) {
        Label bubble = new Label(text);
        bubble.setWrapText(true);
        bubble.setMaxWidth(440);
        bubble.setStyle("-fx-background-color: #800000; -fx-text-fill: white;"
                + "-fx-font-size: 13; -fx-padding: 10 14; -fx-background-radius: 12 12 2 12;");
        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_RIGHT);
        messagesBox.getChildren().add(row);
        scrollToBottom();
    }

    /** Adds a bot bubble and returns its label so callers can update it in place. */
    private Label addBotBubble(String text) {
        Label bubble = new Label(text);
        bubble.setWrapText(true);
        bubble.setMaxWidth(440);
        bubble.setStyle("-fx-background-color: white; -fx-text-fill: #222222;"
                + "-fx-font-size: 13; -fx-padding: 10 14; -fx-background-radius: 12 12 12 2;"
                + "-fx-border-color: #e3e3e3; -fx-border-radius: 12 12 12 2; -fx-border-width: 1;");
        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(bubble, Priority.NEVER);
        row.setPadding(new Insets(0));
        messagesBox.getChildren().add(row);
        scrollToBottom();
        return bubble;
    }

    private void setBusy(boolean busy) {
        btnSend.setDisable(busy);
        tfInput.setDisable(busy);
        if (!busy) Platform.runLater(() -> tfInput.requestFocus());
    }

    private void scrollToBottom() {
        // Defer so layout runs before we jump to the end.
        Platform.runLater(() -> scrollPane.setVvalue(1.0));
    }
}
