package edu.uchicago.ucls.lablife.controllers;

import edu.uchicago.ucls.lablife.auth.AuthConfig;
import edu.uchicago.ucls.lablife.auth.AuthSession;
import edu.uchicago.ucls.lablife.auth.FirebaseAuthService;
import edu.uchicago.ucls.lablife.auth.FirebaseUser;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * The "Sign in with Google" screen shown at launch when nobody is signed in.
 *
 * <p>Delegates the actual OAuth + Firebase token exchange to
 * {@link FirebaseAuthService}, which runs on a background thread so the browser
 * round-trip never freezes the UI. On success it invokes {@link #onSignedIn},
 * letting {@code App} route on to the schedule setup or dashboard.
 */
public class LoginController implements Initializable {

    @FXML private Button            btnGoogle;
    @FXML private Button            btnSkip;
    @FXML private ProgressIndicator spinner;
    @FXML private Label             lblStatus;

    private Runnable onSignedIn;

    /** Called once the user is signed in and persisted to the session. */
    public void setOnSignedIn(Runnable callback) { this.onSignedIn = callback; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        AuthConfig config = AuthConfig.load();
        if (!config.isConfigured()) {
            btnGoogle.setDisable(true);
            lblStatus.setText("Google sign-in isn't configured on this machine yet. "
                + "Add your Firebase credentials to ~/.lablife/firebase.properties "
                + "(see FIREBASE_SETUP.md) and relaunch.");
        }
    }

    @FXML
    private void onSignIn() {
        AuthConfig config = AuthConfig.load();
        setBusy(true);
        lblStatus.setText("Opening your browser to sign in…");

        Task<FirebaseUser> task = new Task<>() {
            @Override
            protected FirebaseUser call() throws Exception {
                return FirebaseAuthService.signInWithGoogle(config);
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            FirebaseUser user = task.getValue();
            if (!user.isLabEmail()) {
                // Not a Lab account — refuse and clear the just-created session.
                edu.uchicago.ucls.lablife.auth.AuthSession.signOut();
                setBusy(false);
                lblStatus.setText("Please sign in with your @ucls.uchicago.edu Lab account.");
                return;
            }
            lblStatus.setText("Welcome, " + user.shortName() + "!");
            if (onSignedIn != null) onSignedIn.run();
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            Throwable ex = task.getException();
            setBusy(false);
            lblStatus.setText("Sign-in failed: "
                + (ex != null && ex.getMessage() != null ? ex.getMessage() : "unknown error")
                + ". Please try again.");
        }));

        new Thread(task, "firebase-sign-in").start();
    }

    /**
     * Skips Google sign-in and continues as a local-only guest. The planner,
     * grades, and schedule all work offline; only cross-device sync is
     * unavailable until the user signs in later.
     */
    @FXML
    private void onSkip() {
        AuthSession.signOut();
        if (onSignedIn != null) onSignedIn.run();
    }

    private void setBusy(boolean busy) {
        btnGoogle.setDisable(busy);
        spinner.setVisible(busy);
        spinner.setManaged(busy);
    }
}
