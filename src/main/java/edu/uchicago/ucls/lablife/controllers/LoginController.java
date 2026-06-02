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
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * The sign-in screen shown at launch when nobody is signed in.
 *
 * <p>Offers two paths, both backed by {@link FirebaseAuthService}: email +
 * password (only needs the Firebase Web API key, works behind a managed Google
 * Workspace) and "Sign in with Google" (the OAuth browser flow, which needs the
 * full OAuth client config). Auth runs on a background thread so the network
 * round-trip never freezes the UI. On success it invokes {@link #onSignedIn},
 * letting {@code App} route on to the schedule setup or dashboard.
 */
public class LoginController implements Initializable {

    @FXML private TextField         txtEmail;
    @FXML private PasswordField     txtPassword;
    @FXML private Button            btnSignIn;
    @FXML private Button            btnCreate;
    @FXML private Button            btnGoogle;
    @FXML private Button            btnSkip;
    @FXML private ProgressIndicator spinner;
    @FXML private Label             lblStatus;

    private Consumer<Boolean> onSignedIn;
    private boolean           googleAvailable;

    /**
     * Called once the user is signed in and persisted to the session. The
     * argument is {@code true} when this was a brand-new account ("Create
     * account") and {@code false} for a returning sign-in, so {@code App} can
     * route new users through first-run setup.
     */
    public void setOnSignedIn(Consumer<Boolean> callback) { this.onSignedIn = callback; }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        AuthConfig config = AuthConfig.load();
        if (!config.hasApiKey()) {
            // Nothing works without the Firebase API key — disable everything.
            txtEmail.setDisable(true);
            txtPassword.setDisable(true);
            btnSignIn.setDisable(true);
            btnCreate.setDisable(true);
            btnGoogle.setDisable(true);
            lblStatus.setText("Sign-in isn't configured on this machine yet. Add "
                + "firebase.apiKey to ~/.lablife/firebase.properties "
                + "(see FIREBASE_SETUP.md) and relaunch.");
        } else {
            // Email/password is fine; Google needs the full OAuth client config.
            googleAvailable = config.isConfigured();
            btnGoogle.setDisable(!googleAvailable);
        }
    }

    @FXML
    private void onPasswordSignIn() {
        String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
        String pass  = txtPassword.getText() == null ? "" : txtPassword.getText();
        if (email.isEmpty() || pass.isEmpty()) {
            lblStatus.setText("Enter your email and password.");
            return;
        }
        AuthConfig config = AuthConfig.load();
        runAuth("Signing in…", false, () -> FirebaseAuthService.signInWithEmail(config, email, pass));
    }

    @FXML
    private void onCreateAccount() {
        String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
        String pass  = txtPassword.getText() == null ? "" : txtPassword.getText();
        if (email.isEmpty() || pass.isEmpty()) {
            lblStatus.setText("Enter the email and password you'd like to use.");
            return;
        }
        if (pass.length() < 6) {
            lblStatus.setText("Password must be at least 6 characters.");
            return;
        }
        AuthConfig config = AuthConfig.load();
        runAuth("Creating your account…", true, () -> FirebaseAuthService.signUpWithEmail(config, email, pass));
    }

    @FXML
    private void onSignIn() {
        AuthConfig config = AuthConfig.load();
        // Google sign-in may be a first-time or returning user; treat as returning.
        runAuth("Opening your browser to sign in…", false, () -> FirebaseAuthService.signInWithGoogle(config));
    }

    /** Shared driver: run an auth call on a worker thread and route the result. */
    private void runAuth(String statusMessage, boolean isNewUser, Callable<FirebaseUser> authCall) {
        setBusy(true);
        lblStatus.setText(statusMessage);

        Task<FirebaseUser> task = new Task<>() {
            @Override protected FirebaseUser call() throws Exception { return authCall.call(); }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            FirebaseUser user = task.getValue();
            if (!user.isLabEmail()) {
                // Not a Lab account — refuse and clear the just-created session.
                AuthSession.signOut();
                setBusy(false);
                lblStatus.setText("Please use your @ucls.uchicago.edu Lab account.");
                return;
            }
            lblStatus.setText("Welcome, " + user.shortName() + "!");
            if (onSignedIn != null) onSignedIn.accept(isNewUser);
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            setBusy(false);
            lblStatus.setText(friendlyError(task.getException()));
        }));

        new Thread(task, "firebase-sign-in").start();
    }

    /**
     * Skips sign-in and continues as a local-only guest. The planner, grades,
     * and schedule all work offline; only cross-device sync is unavailable
     * until the user signs in later.
     */
    @FXML
    private void onSkip() {
        AuthSession.signOut();
        if (onSignedIn != null) onSignedIn.accept(false);
    }

    /** Turns raw Firebase error codes into something a student can act on. */
    private String friendlyError(Throwable ex) {
        String msg = (ex != null && ex.getMessage() != null) ? ex.getMessage() : "unknown error";
        if (msg.contains("EMAIL_NOT_FOUND") || msg.contains("INVALID_LOGIN_CREDENTIALS")
                || msg.contains("INVALID_PASSWORD")) {
            return "Email or password is incorrect. If you're new, tap Create account.";
        }
        if (msg.contains("EMAIL_EXISTS")) {
            return "That email already has an account — try Sign in instead.";
        }
        if (msg.contains("WEAK_PASSWORD")) {
            return "Password is too weak — use at least 6 characters.";
        }
        if (msg.contains("INVALID_EMAIL")) {
            return "That doesn't look like a valid email address.";
        }
        if (msg.contains("OPERATION_NOT_ALLOWED")) {
            return "Email/password sign-in isn't enabled on this Firebase project yet.";
        }
        if (msg.contains("TOO_MANY_ATTEMPTS")) {
            return "Too many attempts. Wait a moment and try again.";
        }
        return "Sign-in failed: " + msg + ". Please try again.";
    }

    private void setBusy(boolean busy) {
        btnSignIn.setDisable(busy);
        btnCreate.setDisable(busy);
        btnGoogle.setDisable(busy || !googleAvailable);
        txtEmail.setDisable(busy);
        txtPassword.setDisable(busy);
        spinner.setVisible(busy);
        spinner.setManaged(busy);
    }
}
