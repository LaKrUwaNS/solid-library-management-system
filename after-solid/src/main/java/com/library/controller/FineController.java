package com.library.controller;

import com.library.model.Fine;
import com.library.model.FinePayment;
import com.library.service.LibraryManagementService;
import com.library.util.AlertHelper;
import com.library.util.SessionManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class FineController {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private Label totalOutstandingLabel;

    @FXML private TableView<Fine> finesTable;
    @FXML private TableColumn<Fine, Integer> colFineId;
    @FXML private TableColumn<Fine, String> colMemberName;
    @FXML private TableColumn<Fine, String> colBookTitle;
    @FXML private TableColumn<Fine, Integer> colOverdueDays;
    @FXML private TableColumn<Fine, String> colAmount;
    @FXML private TableColumn<Fine, String> colPaid;
    @FXML private TableColumn<Fine, String> colBalance;
    @FXML private TableColumn<Fine, String> colPolicy;
    @FXML private TableColumn<Fine, String> colStatus;

    @FXML private Label selectedFineLabel;
    @FXML private Label fineTotalLabel;
    @FXML private Label finePaidLabel;
    @FXML private Label fineBalanceLabel;
    @FXML private TextField paymentAmountField;
    @FXML private ComboBox<String> paymentMethodCombo;
    @FXML private TextField paymentNotesField;
    @FXML private Label statusMessageLabel;

    @FXML private Label paymentHistoryHeading;
    @FXML private TableView<FinePayment> paymentHistoryTable;
    @FXML private TableColumn<FinePayment, Integer> colPayId;
    @FXML private TableColumn<FinePayment, String> colPayAmount;
    @FXML private TableColumn<FinePayment, String> colPayMethod;
    @FXML private TableColumn<FinePayment, String> colPayDate;
    @FXML private TableColumn<FinePayment, String> colPayBy;
    @FXML private TableColumn<FinePayment, String> colPayNotes;

    private final LibraryManagementService libraryService = new LibraryManagementService();
    private Fine selectedFine;

    @FXML
    public void initialize() {
        colFineId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getFineId()));
        colMemberName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMemberName()));
        colBookTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        colOverdueDays.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getOverdueDays()));
        colAmount.setCellValueFactory(c -> new SimpleStringProperty("$" + c.getValue().getAmount().toPlainString()));
        colPaid.setCellValueFactory(c -> new SimpleStringProperty("$" + c.getValue().getPaidAmount().toPlainString()));
        colBalance.setCellValueFactory(c -> new SimpleStringProperty("$" + c.getValue().getRemainingBalance().toPlainString()));
        colPolicy.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPolicyApplied()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        finesTable.setPlaceholder(new Label("No fines match the selected filter."));

        colPayId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPaymentId()));
        colPayAmount.setCellValueFactory(c -> new SimpleStringProperty("$" + c.getValue().getAmount().toPlainString()));
        colPayMethod.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaymentMethod()));
        colPayDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPaymentDate() != null ? c.getValue().getPaymentDate().format(DT_FORMAT) : ""));
        colPayBy.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getReceivedByUsername() != null ? c.getValue().getReceivedByUsername() : "-"));
        colPayNotes.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNotes()));
        paymentHistoryTable.setPlaceholder(new Label("No payments recorded for the selected fine."));

        statusFilterCombo.setItems(FXCollections.observableArrayList("ALL", "OUTSTANDING", "UNPAID", "PARTIAL", "PAID"));
        statusFilterCombo.setValue("ALL");

        paymentMethodCombo.setItems(FXCollections.observableArrayList("CASH", "CARD", "TRANSFER"));
        paymentMethodCombo.setValue("CASH");

        finesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, fine) -> {
            selectedFine = fine;
            updateSelectedFinePanel();
        });

        refreshFines();
    }

    @FXML
    public void refreshFines() {
        try {
            List<Fine> fines = libraryService.loadFines(statusFilterCombo.getValue(), searchField.getText());
            finesTable.setItems(FXCollections.observableArrayList(fines));

            BigDecimal totalOutstanding = fines.stream()
                    .filter(f -> "UNPAID".equalsIgnoreCase(f.getStatus()) || "PARTIAL".equalsIgnoreCase(f.getStatus()))
                    .map(Fine::getRemainingBalance)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalOutstandingLabel.setText("Outstanding: $" + totalOutstanding.toPlainString());
        } catch (RuntimeException ex) {
            AlertHelper.showError("Database Error", ex.getMessage());
        }
    }

    private void updateSelectedFinePanel() {
        clearStatus();
        if (selectedFine == null) {
            selectedFineLabel.setText("None selected");
            fineTotalLabel.setText("$0.00");
            finePaidLabel.setText("$0.00");
            fineBalanceLabel.setText("$0.00");
            paymentHistoryHeading.setText("Payment History (Select a fine)");
            paymentHistoryTable.getItems().clear();
            return;
        }
        selectedFineLabel.setText("#" + selectedFine.getFineId() + " (" + selectedFine.getStatus() + ")");
        fineTotalLabel.setText("$" + selectedFine.getAmount().toPlainString());
        finePaidLabel.setText("$" + selectedFine.getPaidAmount().toPlainString());
        fineBalanceLabel.setText("$" + selectedFine.getRemainingBalance().toPlainString());
        loadPaymentHistory(selectedFine.getFineId());
    }

    private void loadPaymentHistory(int fineId) {
        try {
            paymentHistoryHeading.setText("Payment History — Fine #" + fineId);
            paymentHistoryTable.setItems(FXCollections.observableArrayList(
                    libraryService.loadPaymentsForFine(fineId)
            ));
        } catch (RuntimeException ex) {
            AlertHelper.showError("Database Error", ex.getMessage());
        }
    }

    @FXML
    private void handleFillFullBalance() {
        if (selectedFine == null) {
            showStatus("Select a fine first.", true);
            return;
        }
        paymentAmountField.setText(selectedFine.getRemainingBalance().toPlainString());
    }

    @FXML
    private void handleRecordPayment() {
        if (selectedFine == null) {
            showStatus("Select a fine record to pay.", true);
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(paymentAmountField.getText().trim());
        } catch (NumberFormatException ex) {
            showStatus("Payment amount must be a valid decimal number.", true);
            return;
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            showStatus("Payment amount must be greater than zero.", true);
            return;
        }
        if (amount.compareTo(selectedFine.getRemainingBalance()) > 0) {
            showStatus("Payment cannot exceed remaining balance ($" + selectedFine.getRemainingBalance().toPlainString() + ").", true);
            return;
        }

        try {
            int fineId = selectedFine.getFineId();
            libraryService.recordFinePayment(
                    fineId,
                    amount,
                    paymentMethodCombo.getValue(),
                    SessionManager.getInstance().getCurrentUserId(),
                    paymentNotesField.getText()
            );
            showStatus("Payment of $" + amount.toPlainString() + " recorded successfully.", false);
            paymentAmountField.clear();
            paymentNotesField.clear();
            refreshFines();
            loadPaymentHistory(fineId);

            // Reselect updated fine row
            finesTable.getItems().stream()
                    .filter(f -> f.getFineId() == fineId)
                    .findFirst()
                    .ifPresent(f -> finesTable.getSelectionModel().select(f));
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
