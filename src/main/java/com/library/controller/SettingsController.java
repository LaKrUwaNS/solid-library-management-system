package com.library.controller;

import com.library.model.FinePolicyType;
import com.library.model.User;
import com.library.service.AuthService;
import com.library.service.SettingsService;
import com.library.util.AlertHelper;
import com.library.util.SessionManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.Map;

public class SettingsController {

    @FXML private TextField libraryNameField;
    @FXML private TextField libraryAddressField;
    @FXML private TextField contactEmailField;
    @FXML private TextField defaultLoanDaysField;
    @FXML private TextField maxActiveLoansField;
    @FXML private ComboBox<FinePolicyType> finePolicyCombo;
    @FXML private TextField dailyFineRateField;
    @FXML private TextField graceDaysField;
    @FXML private TextField maxFineCapField;
    @FXML private Label settingsStatusLabel;

    @FXML private Label adminNoticeLabel;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Integer> colUserId;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colFullName;
    @FXML private TableColumn<User, String> colRole;
    @FXML private TableColumn<User, String> colActive;
    @FXML private Button toggleActiveButton;

    @FXML private VBox createUserPane;
    @FXML private TextField newUsernameField;
    @FXML private TextField newFullNameField;
    @FXML private PasswordField newPasswordField;
    @FXML private ComboBox<String> newRoleCombo;
    @FXML private Label userStatusLabel;
    @FXML private Button createUserButton;

    private final SettingsService settingsService = new SettingsService();
    private final AuthService authService = new AuthService();
    private Map<String, Integer> roleMap = Map.of();

    @FXML
    public void initialize() {
        finePolicyCombo.setItems(FXCollections.observableArrayList(FinePolicyType.values()));

        colUserId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getUserId()));
        colUsername.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        colFullName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoleName()));
        colActive.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActive() ? "Active" : "Inactive"));
        usersTable.setPlaceholder(new Label("No staff accounts found."));

        loadSettings();
        configureAdminPermissions();
    }

    @FXML
    public void loadSettings() {
        try {
            Map<String, String> settings = settingsService.loadSettings();
            libraryNameField.setText(settings.getOrDefault("library.name", ""));
            libraryAddressField.setText(settings.getOrDefault("library.address", ""));
            contactEmailField.setText(settings.getOrDefault("library.contact_email", ""));
            defaultLoanDaysField.setText(settings.getOrDefault("borrowing.default_loan_days", "14"));
            maxActiveLoansField.setText(settings.getOrDefault("borrowing.max_active_loans_per_member", "5"));
            finePolicyCombo.setValue(FinePolicyType.fromString(settings.get("fine.policy_type")));
            dailyFineRateField.setText(settings.getOrDefault("fine.daily_rate", "1.50"));
            graceDaysField.setText(settings.getOrDefault("fine.grace_days", "1"));
            maxFineCapField.setText(settings.getOrDefault("fine.max_fine_cap", "50.00"));
            clearLabel(settingsStatusLabel);
        } catch (RuntimeException ex) {
            AlertHelper.showError("Settings Error", ex.getMessage());
        }
    }

    @FXML
    private void handleSaveSettings() {
        try {
            settingsService.saveSettings(
                    libraryNameField.getText(),
                    libraryAddressField.getText(),
                    contactEmailField.getText(),
                    defaultLoanDaysField.getText(),
                    maxActiveLoansField.getText(),
                    finePolicyCombo.getValue(),
                    dailyFineRateField.getText(),
                    graceDaysField.getText(),
                    maxFineCapField.getText()
            );
            showStatus(settingsStatusLabel, "Settings saved to PostgreSQL successfully.", false);
        } catch (RuntimeException ex) {
            showStatus(settingsStatusLabel, ex.getMessage(), true);
        }
    }

    private void configureAdminPermissions() {
        boolean isAdmin = SessionManager.getInstance().isAdmin();
        adminNoticeLabel.setVisible(!isAdmin);
        adminNoticeLabel.setManaged(!isAdmin);
        usersTable.setDisable(!isAdmin);
        toggleActiveButton.setDisable(!isAdmin);
        createUserPane.setDisable(!isAdmin);
        if (isAdmin) {
            loadUsersAndRoles();
        }
    }

    private void loadUsersAndRoles() {
        try {
            roleMap = authService.loadRoles();
            newRoleCombo.setItems(FXCollections.observableArrayList(roleMap.keySet()));
            if (!newRoleCombo.getItems().isEmpty()) {
                newRoleCombo.getSelectionModel().selectFirst();
            }
            usersTable.setItems(FXCollections.observableArrayList(authService.loadAllUsers()));
        } catch (RuntimeException ex) {
            AlertHelper.showError("User Management Error", ex.getMessage());
        }
    }

    @FXML
    private void handleCreateUser() {
        if (!SessionManager.getInstance().isAdmin()) {
            showStatus(userStatusLabel, "Administrator permission is required.", true);
            return;
        }
        String roleName = newRoleCombo.getValue();
        Integer roleId = roleMap.get(roleName);
        if (roleId == null) {
            showStatus(userStatusLabel, "Select a valid role.", true);
            return;
        }
        try {
            authService.createUser(
                    newUsernameField.getText(),
                    newPasswordField.getText(),
                    newFullNameField.getText(),
                    roleId
            );
            newUsernameField.clear();
            newFullNameField.clear();
            newPasswordField.clear();
            loadUsersAndRoles();
            showStatus(userStatusLabel, "Staff account created with hashed password.", false);
        } catch (RuntimeException ex) {
            showStatus(userStatusLabel, ex.getMessage(), true);
        }
    }

    @FXML
    private void handleToggleUserActive() {
        if (!SessionManager.getInstance().isAdmin()) {
            return;
        }
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("No Selection", "Select a staff account first.");
            return;
        }
        Integer currentId = SessionManager.getInstance().getCurrentUserId();
        if (currentId != null && currentId == selected.getUserId()) {
            AlertHelper.showWarning("Action Blocked", "You cannot deactivate your own active session account.");
            return;
        }
        boolean nextActive = !selected.isActive();
        String action = nextActive ? "Activate" : "Deactivate";
        if (!AlertHelper.confirmDestructive(
                action + " User Account",
                action + " user '" + selected.getUsername() + "'?",
                "This updates whether the account can sign in to the system.")) {
            return;
        }
        try {
            authService.setUserActive(selected.getUserId(), nextActive);
            loadUsersAndRoles();
            showStatus(userStatusLabel, "User '" + selected.getUsername() + "' updated to "
                    + (nextActive ? "Active." : "Inactive."), false);
        } catch (RuntimeException ex) {
            showStatus(userStatusLabel, ex.getMessage(), true);
        }
    }

    private void showStatus(Label label, String msg, boolean error) {
        label.getStyleClass().setAll(error ? "error-label" : "success-label");
        label.setText(msg);
        label.setVisible(true);
        label.setManaged(true);
    }

    private void clearLabel(Label label) {
        label.setVisible(false);
        label.setManaged(false);
    }
}
