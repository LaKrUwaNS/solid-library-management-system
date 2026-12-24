package com.library.controller;

import com.library.LibraryApp;
import com.library.model.User;
import com.library.service.SettingsService;
import com.library.util.AlertHelper;
import com.library.util.LogoView;
import com.library.util.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URL;
import java.util.List;

public class MainLayoutController {

    private static final Logger LOGGER = LoggerFactory.getLogger(MainLayoutController.class);

    @FXML private StackPane sidebarLogoContainer;
    @FXML private Button navDashboard;
    @FXML private Button navBooks;
    @FXML private Button navMembers;
    @FXML private Button navBorrowing;
    @FXML private Button navReturns;
    @FXML private Button navFines;
    @FXML private Button navReports;
    @FXML private Button navSettings;

    @FXML private Label currentUserLabel;
    @FXML private Label currentRoleLabel;
    @FXML private Label pageTitleLabel;
    @FXML private Label libraryNameLabel;
    @FXML private StackPane contentContainer;

    private List<Button> navButtons;
    private final SettingsService settingsService = new SettingsService();

    @FXML
    public void initialize() {
        if (sidebarLogoContainer != null) {
            sidebarLogoContainer.getChildren().setAll(LogoView.create(36));
        }
        navButtons = List.of(
                navDashboard, navBooks, navMembers, navBorrowing,
                navReturns, navFines, navReports, navSettings
        );
        User user = SessionManager.getInstance().getCurrentUser();
        if (user != null) {
            currentUserLabel.setText(user.getFullName());
            currentRoleLabel.setText(user.getRoleName());
        }
        refreshLibraryTitle();
        openDashboard();
    }

    public void refreshLibraryTitle() {
        try {
            String name = settingsService.loadSettings().getOrDefault("library.name", "University Central Library");
            libraryNameLabel.setText(name);
        } catch (RuntimeException ex) {
            LOGGER.warn("Could not refresh library name header: {}", ex.getMessage());
        }
    }

    @FXML public void openDashboard() { loadView("/fxml/dashboard.fxml", "Dashboard", navDashboard); }
    @FXML public void openBooks() { loadView("/fxml/books.fxml", "Book & Copy Management", navBooks); }
    @FXML public void openMembers() { loadView("/fxml/members.fxml", "Member Management", navMembers); }
    @FXML public void openBorrowing() { loadView("/fxml/borrowing.fxml", "Borrowing Management", navBorrowing); }
    @FXML public void openReturns() { loadView("/fxml/returns.fxml", "Return Management", navReturns); }
    @FXML public void openFines() { loadView("/fxml/fines.fxml", "Fine Management", navFines); }
    @FXML public void openReports() { loadView("/fxml/reports.fxml", "Library Reports", navReports); }
    @FXML public void openSettings() { loadView("/fxml/settings.fxml", "Application Settings", navSettings); }

    @FXML
    private void handleLogout() {
        LibraryApp.showLogin();
    }

    private void loadView(String fxmlPath, String title, Button activeBtn) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) {
                throw new IllegalStateException("Missing FXML view: " + fxmlPath);
            }
            Parent view = FXMLLoader.load(url);
            contentContainer.getChildren().setAll(view);
            pageTitleLabel.setText(title);
            for (Button btn : navButtons) {
                btn.getStyleClass().remove("nav-button-active");
            }
            if (!activeBtn.getStyleClass().contains("nav-button-active")) {
                activeBtn.getStyleClass().add("nav-button-active");
            }
        } catch (IOException | RuntimeException ex) {
            LOGGER.error("Failed to open view '{}'", fxmlPath, ex);
            AlertHelper.showError("View Error", "Unable to open " + title + ": " + ex.getMessage());
        }
    }
}
