package com.library.controller;

import com.library.LibraryApp;
import com.library.model.User;
import com.library.service.AuthService;
import com.library.util.LogoView;
import com.library.util.SessionManager;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginController {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginController.class);

    @FXML private StackPane logoContainer;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisibleField;
    @FXML private Button togglePasswordButton;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private ProgressIndicator loadingIndicator;

    private final AuthService authService = new AuthService();
    private boolean passwordShown = false;

    @FXML
    public void initialize() {
        logoContainer.getChildren().setAll(LogoView.create(48));

        // Keep hidden and visible password fields synchronized
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());

        usernameField.textProperty().addListener((obs, o, n) -> clearError());
        passwordField.textProperty().addListener((obs, o, n) -> clearError());
    }

    @FXML
    private void handleTogglePassword() {
        passwordShown = !passwordShown;
        passwordVisibleField.setVisible(passwordShown);
        passwordVisibleField.setManaged(passwordShown);
        passwordField.setVisible(!passwordShown);
        passwordField.setManaged(!passwordShown);
        togglePasswordButton.setText(passwordShown ? "Hide" : "Show");
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            showError("Please enter both username and password.");
            return;
        }

        setBusy(true);
        Task<User> task = new Task<>() {
            @Override
            protected User call() {
                return authService.authenticate(username, password);
            }
        };

        task.setOnSucceeded(e -> {
            setBusy(false);
            SessionManager.getInstance().setCurrentUser(task.getValue());
            LibraryApp.showMainLayout();
        });

        task.setOnFailed(e -> {
            setBusy(false);
            Throwable ex = task.getException();
            LOGGER.warn("Login attempt failed for '{}': {}", username, ex != null ? ex.getMessage() : "unknown");
            showError(ex != null ? ex.getMessage() : "Login failed. Please check your credentials.");
        });

        Thread t = new Thread(task, "auth-login-thread");
        t.setDaemon(true);
        t.start();
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        togglePasswordButton.setDisable(busy);
        loadingIndicator.setVisible(busy);
        loadingIndicator.setManaged(busy);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
