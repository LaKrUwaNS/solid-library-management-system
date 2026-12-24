package com.library.controller;

import com.library.model.DashboardStats;
import com.library.model.Loan;
import com.library.service.LibraryManagementService;
import com.library.util.AlertHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.Map;

public class DashboardController {

    private static final Logger LOGGER = LoggerFactory.getLogger(DashboardController.class);

    @FXML private Label totalBooksLabel;
    @FXML private Label availableBooksLabel;
    @FXML private Label borrowedBooksLabel;
    @FXML private Label registeredMembersLabel;
    @FXML private Label overdueLoansLabel;
    @FXML private Label outstandingFinesLabel;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private PieChart categoryPieChart;

    @FXML private TableView<Loan> recentLoansTable;
    @FXML private TableColumn<Loan, Integer> colLoanId;
    @FXML private TableColumn<Loan, String> colCopyCode;
    @FXML private TableColumn<Loan, String> colBookTitle;
    @FXML private TableColumn<Loan, String> colMemberName;
    @FXML private TableColumn<Loan, LocalDate> colBorrowDate;
    @FXML private TableColumn<Loan, LocalDate> colDueDate;
    @FXML private TableColumn<Loan, String> colStatus;

    private final LibraryManagementService libraryService = new LibraryManagementService();

    @FXML
    public void initialize() {
        colLoanId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getLoanId()));
        colCopyCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCopyCode()));
        colBookTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookTitle()));
        colMemberName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMemberName()));
        colBorrowDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getBorrowDate()));
        colDueDate.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDueDate()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDisplayStatus()));
        recentLoansTable.setPlaceholder(new Label("No borrowing activity recorded yet."));

        refreshDashboard();
    }

    @FXML
    public void refreshDashboard() {
        setLoading(true);
        Task<DashboardStats> task = new Task<>() {
            @Override
            protected DashboardStats call() {
                return libraryService.loadDashboardStats();
            }
        };

        task.setOnSucceeded(e -> {
            setLoading(false);
            DashboardStats stats = task.getValue();
            totalBooksLabel.setText(String.valueOf(stats.getTotalBooks()));
            availableBooksLabel.setText(String.valueOf(stats.getAvailableCopies()));
            borrowedBooksLabel.setText(String.valueOf(stats.getBorrowedCopies()));
            registeredMembersLabel.setText(String.valueOf(stats.getRegisteredMembers()));
            overdueLoansLabel.setText(String.valueOf(stats.getOverdueLoans()));
            outstandingFinesLabel.setText("Unpaid Fines: $" + stats.getOutstandingFinesTotal().toPlainString());

            categoryPieChart.getData().clear();
            for (Map.Entry<String, Integer> entry : stats.getBooksByCategory().entrySet()) {
                categoryPieChart.getData().add(new PieChart.Data(entry.getKey(), entry.getValue()));
            }
            recentLoansTable.setItems(FXCollections.observableArrayList(stats.getRecentLoans()));
        });

        task.setOnFailed(e -> {
            setLoading(false);
            Throwable ex = task.getException();
            LOGGER.error("Dashboard load failed", ex);
            AlertHelper.showError("Database Error",
                    "Could not load dashboard metrics: " + (ex != null ? ex.getMessage() : "Unknown error"));
        });

        Thread t = new Thread(task, "dashboard-loader");
        t.setDaemon(true);
        t.start();
    }

    private void setLoading(boolean loading) {
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }
}
