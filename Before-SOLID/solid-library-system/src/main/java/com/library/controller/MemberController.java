package com.library.controller;

import com.library.model.Loan;
import com.library.model.Member;
import com.library.service.LibraryManagementService;
import com.library.util.AlertHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;

public class MemberController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;

    @FXML private TableView<Member> membersTable;
    @FXML private TableColumn<Member, String> colMemberCode;
    @FXML private TableColumn<Member, String> colFullName;
    @FXML private TableColumn<Member, String> colEmail;
    @FXML private TableColumn<Member, String> colPhone;
    @FXML private TableColumn<Member, LocalDate> colRegDate;
    @FXML private TableColumn<Member, String> colStatus;

    @FXML private Label historyHeadingLabel;
    @FXML private TableView<Loan> historyTable;
    @FXML private TableColumn<Loan, Integer> colHistLoanId;
    @FXML private TableColumn<Loan, String> colHistCopy;
    @FXML private TableColumn<Loan, String> colHistBook;
    @FXML private TableColumn<Loan, LocalDate> colHistBorrow;
    @FXML private TableColumn<Loan, LocalDate> colHistDue;
    @FXML private TableColumn<Loan, String> colHistStatus;

    @FXML private Label formHeadingLabel;
    @FXML private TextField memberCodeField;
    @FXML private TextField fullNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField addressField;
    @FXML private ComboBox<String> membershipStatusCombo;
    @FXML private Label statusMessageLabel;

    private final LibraryManagementService libraryService = new LibraryManagementService();
    private Member editingMember;

    @FXML
    public void initialize() {
        colMemberCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMemberCode()));
        colFullName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        colRegDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getRegistrationDate()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMembershipStatus()));
        membersTable.setPlaceholder(new Label("No members found."));

        colHistLoanId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getLoanId()));
        colHistCopy.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCopyCode()));
        colHistBook.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        colHistBorrow.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getBorrowDate()));
        colHistDue.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDueDate()));
        colHistStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDisplayStatus()));
        historyTable.setPlaceholder(new Label("No borrowing history for selected member."));

        statusFilterCombo.setItems(FXCollections.observableArrayList("ALL", "ACTIVE", "INACTIVE", "SUSPENDED"));
        statusFilterCombo.setValue("ALL");

        membershipStatusCombo.setItems(FXCollections.observableArrayList("ACTIVE", "INACTIVE", "SUSPENDED"));
        membershipStatusCombo.setValue("ACTIVE");

        membersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                populateForm(selected);
                loadHistory(selected);
            }
        });

        handleSearch();
        handleNewMember();
    }

    @FXML
    private void handleSearch() {
        try {
            membersTable.setItems(FXCollections.observableArrayList(
                    libraryService.searchMembers(searchField.getText(), statusFilterCombo.getValue())
            ));
        } catch (RuntimeException ex) {
            AlertHelper.showError("Search Error", ex.getMessage());
        }
    }

    @FXML
    private void handleNewMember() {
        editingMember = null;
        membersTable.getSelectionModel().clearSelection();
        formHeadingLabel.setText("Register Member");
        memberCodeField.clear();
        memberCodeField.setDisable(false);
        fullNameField.clear();
        emailField.clear();
        phoneField.clear();
        addressField.clear();
        membershipStatusCombo.setValue("ACTIVE");
        historyHeadingLabel.setText("Borrowing History (Select a member)");
        historyTable.getItems().clear();
        clearStatus();
    }

    private void populateForm(Member m) {
        editingMember = m;
        formHeadingLabel.setText("Edit Member (" + m.getMemberCode() + ")");
        memberCodeField.setText(m.getMemberCode());
        memberCodeField.setDisable(true);
        fullNameField.setText(m.getFullName());
        emailField.setText(m.getEmail());
        phoneField.setText(m.getPhone());
        addressField.setText(m.getAddress());
        membershipStatusCombo.setValue(m.getMembershipStatus());
        clearStatus();
    }

    private void loadHistory(Member m) {
        try {
            historyHeadingLabel.setText("Borrowing History — " + m.getFullName() + " (" + m.getMemberCode() + ")");
            historyTable.setItems(FXCollections.observableArrayList(
                    libraryService.loadMemberBorrowingHistory(m.getMemberId())
            ));
        } catch (RuntimeException ex) {
            AlertHelper.showError("History Error", ex.getMessage());
        }
    }

    @FXML
    private void handleSaveMember() {
        try {
            Member m = editingMember != null ? editingMember : new Member();
            if (editingMember == null) {
                m.setMemberCode(memberCodeField.getText());
            }
            m.setFullName(fullNameField.getText());
            m.setEmail(emailField.getText());
            m.setPhone(phoneField.getText());
            m.setAddress(addressField.getText());
            m.setMembershipStatus(membershipStatusCombo.getValue());

            if (editingMember == null) {
                libraryService.registerMember(m);
                showStatus("Member registered successfully.", false);
                handleNewMember();
            } else {
                libraryService.updateMember(m);
                showStatus("Member updated successfully.", false);
            }
            handleSearch();
        } catch (RuntimeException ex) {
            showStatus(ex.getMessage(), true);
        }
    }

    @FXML
    private void handleDeactivateMember() {
        Member selected = membersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("No Selection", "Select a member to deactivate.");
            return;
        }
        if (AlertHelper.confirmDestructive("Deactivate Member",
                "Deactivate " + selected.getFullName() + "?",
                "Deactivated members cannot borrow new books.")) {
            try {
                libraryService.deactivateMember(selected.getMemberId());
                handleSearch();
            } catch (RuntimeException ex) {
                AlertHelper.showError("Deactivate Failed", ex.getMessage());
            }
        }
    }

    @FXML
    private void handleDeleteMember() {
        Member selected = membersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("No Selection", "Select a member to delete.");
            return;
        }
        if (AlertHelper.confirmDestructive("Delete Member",
                "Delete " + selected.getFullName() + "?",
                "Members with loan or fine history cannot be deleted; use Deactivate instead.")) {
            try {
                libraryService.deleteMember(selected.getMemberId());
                handleNewMember();
                handleSearch();
            } catch (RuntimeException ex) {
                AlertHelper.showError("Delete Failed", ex.getMessage());
            }
        }
    }

    private void showStatus(String msg, boolean error) {
        statusMessageLabel.getStyleClass().setAll(error ? "error-label" : "success-label");
        statusMessageLabel.setText(msg);
        statusMessageLabel.setVisible(true);
        statusMessageLabel.setManaged(true);
    }

    private void clearStatus() {
        statusMessageLabel.setVisible(false);
        statusMessageLabel.setManaged(false);
    }
}
