package com.library.controller;

import com.library.model.BookReturn;
import com.library.model.Loan;
import com.library.model.PhysicalBook;
import com.library.service.LibraryManagementService;
import com.library.util.AlertHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReportController {

    private static final String REPORT_INVENTORY = "Book Inventory Report";
    private static final String REPORT_BORROWING = "Borrowing Report";
    private static final String REPORT_RETURNS = "Return Report";
    private static final String REPORT_OVERDUE = "Overdue Loans Report";
    private static final String REPORT_MEMBER_ACTIVITY = "Member Activity Report";

    @FXML private ComboBox<String> reportTypeCombo;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private TextField searchField;
    @FXML private Label statusMessageLabel;
    @FXML private Label reportTitleLabel;
    @FXML private Label rowCountLabel;
    @FXML private TableView<String[]> reportTable;

    private final LibraryManagementService libraryService = new LibraryManagementService();
    private List<String> currentHeaders = List.of();
    private List<String[]> currentRows = List.of();

    @FXML
    public void initialize() {
        reportTypeCombo.setItems(FXCollections.observableArrayList(
                REPORT_INVENTORY,
                REPORT_BORROWING,
                REPORT_RETURNS,
                REPORT_OVERDUE,
                REPORT_MEMBER_ACTIVITY
        ));
        reportTypeCombo.setValue(REPORT_INVENTORY);
        reportTable.setPlaceholder(new Label("No records match the selected report filters."));
        handleGenerateReport();
    }

    @FXML
    private void handleGenerateReport() {
        clearStatus();
        String type = reportTypeCombo.getValue();
        String keyword = searchField.getText();
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();

        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            showStatus("'To Date' cannot be earlier than 'From Date'.", true);
            return;
        }

        try {
            switch (type) {
                case REPORT_INVENTORY -> buildInventoryReport(keyword);
                case REPORT_BORROWING -> buildBorrowingReport(keyword, fromDate, toDate);
                case REPORT_RETURNS -> buildReturnReport(keyword, fromDate, toDate);
                case REPORT_OVERDUE -> buildOverdueReport(keyword, fromDate, toDate);
                case REPORT_MEMBER_ACTIVITY -> buildMemberActivityReport(keyword);
                default -> {
                    currentHeaders = List.of();
                    currentRows = List.of();
                }
            }
            renderTable(type);
        } catch (RuntimeException ex) {
            AlertHelper.showError("Report Error", "Failed to generate report: " + ex.getMessage());
        }
    }

    private void buildInventoryReport(String keyword) {
        currentHeaders = List.of("Book ID", "ISBN", "Title", "Author", "Category", "Year", "Total Copies", "Available", "Ref Only");
        List<PhysicalBook> books = libraryService.searchBooks(keyword, null);
        List<String[]> rows = new ArrayList<>();
        for (PhysicalBook b : books) {
            rows.add(new String[]{
                    String.valueOf(b.getBookId()),
                    b.getIsbn(),
                    b.getTitle(),
                    b.getAuthorName(),
                    b.getCategoryName(),
                    String.valueOf(b.getPublicationYear()),
                    String.valueOf(b.getTotalCopies()),
                    String.valueOf(b.getAvailableCopies()),
                    b.isReferenceOnly() ? "Yes" : "No"
            });
        }
        currentRows = rows;
    }

    private void buildBorrowingReport(String keyword, LocalDate fromDate, LocalDate toDate) {
        currentHeaders = List.of("Loan #", "Copy Code", "Book Title", "Member Code", "Member Name", "Borrow Date", "Due Date", "Status");
        List<Loan> loans = libraryService.loadLoans(false, false, keyword);
        List<String[]> rows = new ArrayList<>();
        for (Loan l : loans) {
            if (isWithinRange(l.getBorrowDate(), fromDate, toDate)) {
                rows.add(new String[]{
                        String.valueOf(l.getLoanId()),
                        l.getCopyCode(),
                        l.getBookTitle(),
                        l.getMemberCode(),
                        l.getMemberName(),
                        String.valueOf(l.getBorrowDate()),
                        String.valueOf(l.getDueDate()),
                        l.getDisplayStatus()
                });
            }
        }
        currentRows = rows;
    }

    private void buildReturnReport(String keyword, LocalDate fromDate, LocalDate toDate) {
        currentHeaders = List.of("Return #", "Loan #", "Copy Code", "Book Title", "Member", "Due Date", "Return Date", "Overdue Days", "Notes");
        List<BookReturn> returns = libraryService.loadReturnHistory(keyword);
        List<String[]> rows = new ArrayList<>();
        for (BookReturn r : returns) {
            if (isWithinRange(r.getReturnDate(), fromDate, toDate)) {
                rows.add(new String[]{
                        String.valueOf(r.getReturnId()),
                        String.valueOf(r.getLoanId()),
                        r.getCopyCode(),
                        r.getBookTitle(),
                        r.getMemberName(),
                        String.valueOf(r.getDueDate()),
                        String.valueOf(r.getReturnDate()),
                        String.valueOf(r.getOverdueDays()),
                        r.getConditionNotes() != null ? r.getConditionNotes() : ""
                });
            }
        }
        currentRows = rows;
    }

    private void buildOverdueReport(String keyword, LocalDate fromDate, LocalDate toDate) {
        currentHeaders = List.of("Loan #", "Copy Code", "Book Title", "Member Code", "Member Name", "Due Date", "Overdue Days");
        List<Loan> loans = libraryService.loadLoans(true, true, keyword);
        List<String[]> rows = new ArrayList<>();
        for (Loan l : loans) {
            if (isWithinRange(l.getDueDate(), fromDate, toDate)) {
                rows.add(new String[]{
                        String.valueOf(l.getLoanId()),
                        l.getCopyCode(),
                        l.getBookTitle(),
                        l.getMemberCode(),
                        l.getMemberName(),
                        String.valueOf(l.getDueDate()),
                        String.valueOf(l.getOverdueDays())
                });
            }
        }
        currentRows = rows;
    }

    private void buildMemberActivityReport(String keyword) {
        currentHeaders = List.of("Member Code", "Full Name", "Status", "Total Loans", "Active Loans", "Unpaid Fines ($)");
        List<String[]> all = libraryService.loadMemberActivityReport();
        if (keyword == null || keyword.isBlank()) {
            currentRows = all;
            return;
        }
        String needle = keyword.trim().toLowerCase();
        List<String[]> filtered = new ArrayList<>();
        for (String[] row : all) {
            if (row[0].toLowerCase().contains(needle) || row[1].toLowerCase().contains(needle)) {
                filtered.add(row);
            }
        }
        currentRows = filtered;
    }

    private boolean isWithinRange(LocalDate date, LocalDate fromDate, LocalDate toDate) {
        if (date == null) {
            return true;
        }
        if (fromDate != null && date.isBefore(fromDate)) {
            return false;
        }
        if (toDate != null && date.isAfter(toDate)) {
            return false;
        }
        return true;
    }

    private void renderTable(String title) {
        reportTitleLabel.setText(title);
        rowCountLabel.setText(currentRows.size() + " row(s)");
        reportTable.getColumns().clear();
        for (int i = 0; i < currentHeaders.size(); i++) {
            final int colIndex = i;
            TableColumn<String[], String> col = new TableColumn<>(currentHeaders.get(i));
            col.setCellValueFactory(data -> {
                String[] row = data.getValue();
                return new SimpleStringProperty(colIndex < row.length ? row[colIndex] : "");
            });
            col.setPrefWidth(130);
            reportTable.getColumns().add(col);
        }
        reportTable.setItems(FXCollections.observableArrayList(currentRows));
    }

    @FXML
    private void handleExportCsv() {
        if (currentHeaders.isEmpty()) {
            showStatus("Generate a report before exporting.", true);
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Report as CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));
        String defaultName = reportTypeCombo.getValue().toLowerCase().replace(" ", "-") + ".csv";
        chooser.setInitialFileName(defaultName);

        File file = chooser.showSaveDialog(reportTable.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            libraryService.exportReportToCsv(file.toPath(), currentHeaders, currentRows);
            showStatus("Report exported to " + file.getAbsolutePath(), false);
        } catch (RuntimeException ex) {
            showStatus("Export failed: " + ex.getMessage(), true);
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
