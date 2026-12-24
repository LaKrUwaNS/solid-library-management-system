package com.library.controller;

import com.library.model.BookCopy;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.service.LibraryManagementService;
import com.library.service.SettingsService;
import com.library.util.AlertHelper;
import com.library.util.SessionManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;

public class BorrowingController {

    @FXML private ComboBox<Member> memberCombo;
    @FXML private ComboBox<BookCopy> copyCombo;
    @FXML private DatePicker borrowDatePicker;
    @FXML private DatePicker dueDatePicker;
    @FXML private Label issueStatusLabel;

    @FXML private TextField searchField;
    @FXML private TableView<Loan> activeLoansTable;
    @FXML private TableColumn<Loan, Integer> colLoanId;
    @FXML private TableColumn<Loan, String> colCopyCode;
    @FXML private TableColumn<Loan, String> colBookTitle;
    @FXML private TableColumn<Loan, String> colMemberCode;
    @FXML private TableColumn<Loan, String> colMemberName;
    @FXML private TableColumn<Loan, LocalDate> colBorrowDate;
    @FXML private TableColumn<Loan, LocalDate> colDueDate;
    @FXML private TableColumn<Loan, String> colStatus;

    private final LibraryManagementService libraryService = new LibraryManagementService();
    private final SettingsService settingsService = new SettingsService();

    @FXML
    public void initialize() {
        colLoanId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getLoanId()));
        colCopyCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCopyCode()));
        colBookTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        colMemberCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMemberCode()));
        colMemberName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMemberName()));
        colBorrowDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getBorrowDate()));
        colDueDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDueDate()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDisplayStatus()));
        activeLoansTable.setPlaceholder(new Label("No active loans found."));

        resetDates();
        refreshData();
    }

    private void resetDates() {
        int defaultDays = 14;
        try {
            defaultDays = settingsService.getDefaultLoanDays();
        } catch (RuntimeException ignored) {
        }
        LocalDate today = LocalDate.now();
        borrowDatePicker.setValue(today);
        dueDatePicker.setValue(today.plusDays(defaultDays));
    }

    @FXML
    public void refreshData() {
        try {
            memberCombo.setItems(FXCollections.observableArrayList(
                    libraryService.searchMembers(null, "ACTIVE")
            ));
            copyCombo.setItems(FXCollections.observableArrayList(
                    libraryService.loadAvailableCopies()
            ));
            activeLoansTable.setItems(FXCollections.observableArrayList(
                    libraryService.loadLoans(true, false, searchField.getText())
            ));
        } catch (RuntimeException ex) {
            AlertHelper.showError("Database Error", ex.getMessage());
        }
    }

    @FXML
    private void handleIssueBook() {
        Member member = memberCombo.getValue();
        BookCopy copy = copyCombo.getValue();
        if (member == null || copy == null) {
            showStatus("Please select both an active member and an available copy.", true);
            return;
        }
        try {
            int loanId = libraryService.issueLoan(
                    copy.getCopyId(),
                    member.getMemberId(),
                    SessionManager.getInstance().getCurrentUserId(),
                    borrowDatePicker.getValue(),
                    dueDatePicker.getValue()
            );
            showStatus("Loan #" + loanId + " issued successfully for copy " + copy.getCopyCode() + ".", false);
            resetDates();
            refreshData();
        } catch (RuntimeException ex) {
            showStatus(ex.getMessage(), true);
        }
    }

    private void showStatus(String msg, boolean error) {
        issueStatusLabel.getStyleClass().setAll(error ? "error-label" : "success-label");
        issueStatusLabel.setText(msg);
        issueStatusLabel.setVisible(true);
        issueStatusLabel.setManaged(true);
    }
}
