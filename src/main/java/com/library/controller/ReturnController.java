package com.library.controller;

import com.library.model.BookReturn;
import com.library.model.Loan;
import com.library.service.FineCalculator;
import com.library.service.LibraryManagementService;
import com.library.util.AlertHelper;
import com.library.util.SessionManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ReturnController {

    @FXML private TextField loanSearchField;
    @FXML private TableView<Loan> activeLoansTable;
    @FXML private TableColumn<Loan, Integer> colLoanId;
    @FXML private TableColumn<Loan, String> colCopyCode;
    @FXML private TableColumn<Loan, String> colBookTitle;
    @FXML private TableColumn<Loan, String> colMemberName;
    @FXML private TableColumn<Loan, LocalDate> colBorrowDate;
    @FXML private TableColumn<Loan, LocalDate> colDueDate;
    @FXML private TableColumn<Loan, String> colStatus;

    @FXML private Label selectedLoanLabel;
    @FXML private Label selectedMemberLabel;
    @FXML private Label selectedBookLabel;
    @FXML private DatePicker returnDatePicker;
    @FXML private Label overdueDaysLabel;
    @FXML private Label estimatedFineLabel;
    @FXML private TextArea conditionNotesArea;
    @FXML private Label statusMessageLabel;

    @FXML private TextField historySearchField;
    @FXML private TableView<BookReturn> returnHistoryTable;
    @FXML private TableColumn<BookReturn, Integer> colHistReturnId;
    @FXML private TableColumn<BookReturn, Integer> colHistLoanId;
    @FXML private TableColumn<BookReturn, String> colHistCopy;
    @FXML private TableColumn<BookReturn, String> colHistBook;
    @FXML private TableColumn<BookReturn, String> colHistMember;
    @FXML private TableColumn<BookReturn, LocalDate> colHistDue;
    @FXML private TableColumn<BookReturn, LocalDate> colHistReturnDate;
    @FXML private TableColumn<BookReturn, Integer> colHistOverdue;
    @FXML private TableColumn<BookReturn, String> colHistNotes;

    private final LibraryManagementService libraryService = new LibraryManagementService();
    private final FineCalculator fineCalculator = new FineCalculator();
    private Loan selectedLoan;

    @FXML
    public void initialize() {
        colLoanId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getLoanId()));
        colCopyCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCopyCode()));
        colBookTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        colMemberName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMemberName()));
        colBorrowDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getBorrowDate()));
        colDueDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDueDate()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDisplayStatus()));
        activeLoansTable.setPlaceholder(new Label("No active loans available for return."));

        colHistReturnId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getReturnId()));
        colHistLoanId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getLoanId()));
        colHistCopy.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCopyCode()));
        colHistBook.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        colHistMember.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMemberName()));
        colHistDue.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDueDate()));
        colHistReturnDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getReturnDate()));
        colHistOverdue.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getOverdueDays()));
        colHistNotes.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getConditionNotes()));
        returnHistoryTable.setPlaceholder(new Label("No returned books recorded yet."));

        returnDatePicker.setValue(LocalDate.now());

        activeLoansTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, loan) -> {
            selectedLoan = loan;
            updateSelectedLoanDetails();
        });

        refreshData();
        refreshHistory();
    }

    @FXML
    public void refreshData() {
        try {
            activeLoansTable.setItems(FXCollections.observableArrayList(
                    libraryService.loadLoans(true, false, loanSearchField.getText())
            ));
        } catch (RuntimeException ex) {
            AlertHelper.showError("Database Error", ex.getMessage());
        }
    }

    @FXML
    public void refreshHistory() {
        try {
            returnHistoryTable.setItems(FXCollections.observableArrayList(
                    libraryService.loadReturnHistory(historySearchField.getText())
            ));
        } catch (RuntimeException ex) {
            AlertHelper.showError("Database Error", ex.getMessage());
        }
    }

    private void updateSelectedLoanDetails() {
        clearStatus();
        if (selectedLoan == null) {
            selectedLoanLabel.setText("None selected");
            selectedMemberLabel.setText("-");
            selectedBookLabel.setText("-");
            overdueDaysLabel.setText("0");
            estimatedFineLabel.setText("$0.00");
            return;
        }
        selectedLoanLabel.setText("#" + selectedLoan.getLoanId() + " (" + selectedLoan.getDisplayStatus() + ")");
        selectedMemberLabel.setText(selectedLoan.getMemberName() + " (" + selectedLoan.getMemberCode() + ")");
        selectedBookLabel.setText(selectedLoan.getBookTitle() + " [" + selectedLoan.getCopyCode() + "]");
        updateFinePreview();
    }

    @FXML
    private void updateFinePreview() {
        if (selectedLoan == null || returnDatePicker.getValue() == null) {
            overdueDaysLabel.setText("0");
            estimatedFineLabel.setText("$0.00");
            return;
        }
        try {
            LocalDate returnDate = returnDatePicker.getValue();
            int overdueDays = fineCalculator.calculateOverdueDays(selectedLoan.getDueDate(), returnDate);
            BigDecimal fine = libraryService.previewCurrentFine(selectedLoan, returnDate);
            overdueDaysLabel.setText(String.valueOf(overdueDays));
            estimatedFineLabel.setText("$" + fine.toPlainString());
        } catch (RuntimeException ex) {
            overdueDaysLabel.setText("0");
            estimatedFineLabel.setText("$0.00");
        }
    }

    @FXML
    private void handleProcessReturn() {
        if (selectedLoan == null) {
            showStatus("Please select an active loan to return.", true);
            return;
        }
        LocalDate returnDate = returnDatePicker.getValue();
        if (returnDate == null) {
            showStatus("Please select a return date.", true);
            return;
        }
        if (returnDate.isBefore(selectedLoan.getBorrowDate())) {
            showStatus("Return date cannot be earlier than borrow date (" + selectedLoan.getBorrowDate() + ").", true);
            return;
        }

        boolean confirmed = AlertHelper.confirmDestructive(
                "Confirm Book Return",
                "Return copy " + selectedLoan.getCopyCode() + " (" + selectedLoan.getBookTitle() + ")?",
                "Estimated fine: " + estimatedFineLabel.getText() + " | Overdue days: " + overdueDaysLabel.getText()
        );
        if (!confirmed) {
            return;
        }

        try {
            BigDecimal assessedFine = libraryService.returnLoan(
                    selectedLoan,
                    SessionManager.getInstance().getCurrentUserId(),
                    returnDate,
                    conditionNotesArea.getText()
            );
            String msg = assessedFine.compareTo(BigDecimal.ZERO) > 0
                    ? "Return recorded. Overdue fine assessed: $" + assessedFine.toPlainString()
                    : "Return recorded successfully. No fine assessed.";
            showStatus(msg, false);
            selectedLoan = null;
            conditionNotesArea.clear();
            updateSelectedLoanDetails();
            refreshData();
            refreshHistory();
        } catch (RuntimeException ex) {
            showStatus(ex.getMessage(), true);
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
