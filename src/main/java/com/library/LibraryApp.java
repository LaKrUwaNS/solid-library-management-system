package com.library;

import com.library.database.AdminBootstrap;
import com.library.database.DatabaseConnectionManager;
import com.library.util.AlertHelper;
import com.library.util.SessionManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URL;

/**
 * Main JavaFX application class managing primary stage and root scene transitions.
 */
public class LibraryApp extends Application {

    private static final Logger LOGGER = LoggerFactory.getLogger(LibraryApp.class);
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        primaryStage.setTitle("SOLID Library Management System");
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(680);
        try {
            new AdminBootstrap(new DatabaseConnectionManager()).ensureInitialAdmin();
        } catch (RuntimeException ex) {
            LOGGER.warn("Skipping initial admin bootstrap: {}", ex.getMessage());
        }
        showLogin();
        primaryStage.show();
    }

    public static void showLogin() {
        SessionManager.getInstance().logout();
        loadScene("/fxml/login.fxml", 960, 640);
    }

    public static void showMainLayout() {
        loadScene("/fxml/main-layout.fxml", 1280, 800);
    }

    private static void loadScene(String fxmlPath, double width, double height) {
        try {
            URL resource = LibraryApp.class.getResource(fxmlPath);
            if (resource == null) {
                throw new IllegalStateException("FXML resource not found: " + fxmlPath);
            }
            Parent root = FXMLLoader.load(resource);
            Scene scene = new Scene(root, width, height);
            URL css = LibraryApp.class.getResource("/css/styles.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            }
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
        } catch (IOException | RuntimeException ex) {
            LOGGER.error("Failed to load scene '{}'", fxmlPath, ex);
            AlertHelper.showError("UI Navigation Error",
                    "Could not load view " + fxmlPath + ": " + ex.getMessage());
        }
    }
}
