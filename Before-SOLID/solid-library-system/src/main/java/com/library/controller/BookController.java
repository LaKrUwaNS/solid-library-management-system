package com.library.controller;

import com.library.model.BookCopy;
import com.library.model.Category;
import com.library.model.PhysicalBook;
import com.library.service.LibraryManagementService;
import com.library.util.AlertHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

public class BookController {

    @FXML private TextField searchField;
    @FXML private ComboBox<Category> categoryFilterCombo;

    @FXML private TableView<PhysicalBook> booksTable;
    @FXML private TableColumn<PhysicalBook, Integer> colBookId;
    @FXML private TableColumn<PhysicalBook, String> colIsbn;
    @FXML private TableColumn<PhysicalBook, String> colTitle;
    @FXML private TableColumn<PhysicalBook, String> colAuthor;
    @FXML private TableColumn<PhysicalBook, String> colCategory;
    @FXML private TableColumn<PhysicalBook, Integer> colYear;
    @FXML private TableColumn<PhysicalBook, Integer> colTotalCopies;
    @FXML private TableColumn<PhysicalBook, Integer> colAvailableCopies;
    @FXML private TableColumn<PhysicalBook, String> colRefOnly;

    @FXML private Label formHeadingLabel;
    @FXML private TextField isbnField;
    @FXML private TextField titleField;
    @FXML private TextField authorField;
    @FXML private TextField publisherField;
    @FXML private ComboBox<String> categoryInputCombo;
    @FXML private TextField yearField;
    @FXML private Label initialCopiesLabel;
    @FXML private TextField initialCopiesField;
    @FXML private CheckBox referenceOnlyCheck;
    @FXML private Label statusMessageLabel;

    private final LibraryManagementService libraryService = new LibraryManagementService();
    private PhysicalBook editingBook;

    @FXML
    public void initialize() {
        colBookId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getBookId()));
        colIsbn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIsbn()));
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colAuthor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAuthorName()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategoryName()));
        colYear.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPublicationYear()));
        colTotalCopies.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTotalCopies()));
        colAvailableCopies.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getAvailableCopies()));
        colRefOnly.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isReferenceOnly() ? "Yes" : "No"));
        booksTable.setPlaceholder(new Label("No books match your search criteria."));

        booksTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                populateFormForEdit(selected);
            }
        });

        loadCategories();
        handleSearch();
        handleNewBook();
    }

    private void loadCategories() {
        try {
            List<Category> categories = libraryService.loadCategories();
            Category all = new Category(0, "All Categories", "");
            categoryFilterCombo.getItems().setAll(all);
            categoryFilterCombo.getItems().addAll(categories);
            categoryFilterCombo.getSelectionModel().selectFirst();

            categoryInputCombo.setItems(FXCollections.observableArrayList(
                    categories.stream().map(Category::getCategoryName).toList()
            ));
        } catch (RuntimeException ex) {
            AlertHelper.showError("Database Error", ex.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        try {
            Category selectedCat = categoryFilterCombo.getValue();
            Integer catId = (selectedCat != null && selectedCat.getCategoryId() > 0)
                    ? selectedCat.getCategoryId() : null;
            List<PhysicalBook> results = libraryService.searchBooks(searchField.getText(), catId);
            booksTable.setItems(FXCollections.observableArrayList(results));
        } catch (RuntimeException ex) {
            AlertHelper.showError("Search Error", ex.getMessage());
        }
    }

    @FXML
    private void handleClearFilters() {
        searchField.clear();
        categoryFilterCombo.getSelectionModel().selectFirst();
        handleSearch();
    }

    @FXML
    private void handleGenerateIsbn() {
        try {
            String generated = libraryService.generateUniqueIsbn("978");
            isbnField.setText(generated);
            showSuccess("Generated checksum-valid ISBN-13 candidate (not officially registered).");
        } catch (RuntimeException ex) {
            showError("Could not generate ISBN: " + ex.getMessage());
        }
    }

    @FXML
    private void handleNewBook() {
        editingBook = null;
        booksTable.getSelectionModel().clearSelection();
        formHeadingLabel.setText("Add New Book");
        isbnField.clear();
        titleField.clear();
        authorField.clear();
        publisherField.clear();
        categoryInputCombo.getEditor().clear();
        categoryInputCombo.setValue(null);
        yearField.clear();
        initialCopiesField.setText("1");
        initialCopiesField.setDisable(false);
        initialCopiesField.setVisible(true);
        initialCopiesField.setManaged(true);
        initialCopiesLabel.setVisible(true);
        initialCopiesLabel.setManaged(true);
        referenceOnlyCheck.setSelected(false);
        clearStatus();
    }

    private void populateFormForEdit(PhysicalBook book) {
        editingBook = book;
        formHeadingLabel.setText("Edit Book #" + book.getBookId());
        isbnField.setText(book.getIsbn());
        titleField.setText(book.getTitle());
        authorField.setText(book.getAuthorName());
        publisherField.setText(book.getPublisher());
        categoryInputCombo.setValue(book.getCategoryName());
        categoryInputCombo.getEditor().setText(book.getCategoryName());
        yearField.setText(String.valueOf(book.getPublicationYear()));
        initialCopiesField.setVisible(false);
        initialCopiesField.setManaged(false);
        initialCopiesLabel.setVisible(false);
        initialCopiesLabel.setManaged(false);
        referenceOnlyCheck.setSelected(book.isReferenceOnly());
        clearStatus();
    }

    @FXML
    private void handleSaveBook() {
        try {
            PhysicalBook book = editingBook != null ? editingBook : new PhysicalBook();
            book.setIsbn(isbnField.getText());
            book.setTitle(titleField.getText());
            book.setPublisher(publisherField.getText());
            book.setReferenceOnly(referenceOnlyCheck.isSelected());

            int year;
            try {
                year = Integer.parseInt(yearField.getText().trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Publication year must be a valid number.");
            }
            book.setPublicationYear(year);

            String author = authorField.getText();
            String category = categoryInputCombo.getEditor().getText();
            if (category == null || category.isBlank()) {
                category = categoryInputCombo.getValue();
            }

            if (editingBook == null) {
                int copies;
                try {
                    copies = Integer.parseInt(initialCopiesField.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Initial copies must be a valid number.");
                }
                libraryService.registerBook(book, author, category, copies);
                showSuccess("Book registered successfully.");
            } else {
                libraryService.updateBook(book, author, category);
                showSuccess("Book updated successfully.");
            }

            loadCategories();
            handleSearch();
            if (editingBook == null) {
                handleNewBook();
            }
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    @FXML
    private void handleDeleteBook() {
        PhysicalBook selected = booksTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("No Selection", "Select a book from the catalog to delete.");
            return;
        }
        boolean confirmed = AlertHelper.confirmDestructive(
                "Confirm Book Deletion",
                "Delete '" + selected.getTitle() + "'?",
                "This removes the book and all its copies if no loan history exists."
        );
        if (!confirmed) {
            return;
        }
        try {
            libraryService.deleteBook(selected.getBookId());
            handleNewBook();
            handleSearch();
            AlertHelper.showInfo("Deleted", "Book removed from catalog.");
        } catch (RuntimeException ex) {
            AlertHelper.showError("Delete Failed", ex.getMessage());
        }
    }

    @FXML
    private void handleManageCopies() {
        PhysicalBook selected = booksTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("No Selection", "Select a book first to manage its copies.");
            return;
        }

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Manage Copies - " + selected.getTitle());

        TableView<BookCopy> copyTable = new TableView<>();
        TableColumn<BookCopy, String> colCode = new TableColumn<>("Copy Code");
        colCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCopyCode()));
        colCode.setPrefWidth(130);
        TableColumn<BookCopy, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        colStatus.setPrefWidth(120);
        TableColumn<BookCopy, String> colShelf = new TableColumn<>("Shelf Location");
        colShelf.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getShelfLocation()));
        colShelf.setPrefWidth(150);
        copyTable.getColumns().addAll(colCode, colStatus, colShelf);
        copyTable.setPlaceholder(new Label("No physical copies recorded for this book."));

        Runnable refreshCopies = () -> copyTable.setItems(
                FXCollections.observableArrayList(libraryService.loadCopiesForBook(selected.getBookId()))
        );
        refreshCopies.run();

        TextField newCodeField = new TextField();
        newCodeField.setPromptText("Copy code (e.g. BK-0010-C3)");
        TextField shelfField = new TextField("MAIN-STACK");
        shelfField.setPromptText("Shelf");
        Button addCopyBtn = new Button("Add Copy");
        addCopyBtn.getStyleClass().add("btn-success");
        addCopyBtn.setOnAction(ev -> {
            try {
                libraryService.addCopy(selected.getBookId(), newCodeField.getText(), shelfField.getText());
                newCodeField.clear();
                refreshCopies.run();
                handleSearch();
            } catch (RuntimeException ex) {
                AlertHelper.showError("Add Copy Failed", ex.getMessage());
            }
        });

        ComboBox<String> statusBox = new ComboBox<>(
                FXCollections.observableArrayList("AVAILABLE", "MAINTENANCE", "LOST")
        );
        statusBox.setValue("AVAILABLE");
        Button updateStatusBtn = new Button("Update Status");
        updateStatusBtn.getStyleClass().add("btn-primary");
        updateStatusBtn.setOnAction(ev -> {
            BookCopy c = copyTable.getSelectionModel().getSelectedItem();
            if (c == null) {
                AlertHelper.showWarning("Select Copy", "Select a copy first.");
                return;
            }
            if ("BORROWED".equalsIgnoreCase(c.getStatus())) {
                AlertHelper.showWarning("Copy Borrowed", "Return the active loan before changing copy status.");
                return;
            }
            try {
                libraryService.updateCopyStatus(c.getCopyId(), statusBox.getValue(), c.getShelfLocation());
                refreshCopies.run();
                handleSearch();
            } catch (RuntimeException ex) {
                AlertHelper.showError("Update Failed", ex.getMessage());
            }
        });

        Button deleteCopyBtn = new Button("Delete Copy");
        deleteCopyBtn.getStyleClass().add("btn-danger");
        deleteCopyBtn.setOnAction(ev -> {
            BookCopy c = copyTable.getSelectionModel().getSelectedItem();
            if (c == null) {
                return;
            }
            if (AlertHelper.confirmDestructive("Delete Copy", "Remove copy " + c.getCopyCode() + "?",
                    "Copies with existing loan history cannot be deleted.")) {
                try {
                    libraryService.deleteCopy(c.getCopyId());
                    refreshCopies.run();
                    handleSearch();
                } catch (RuntimeException ex) {
                    AlertHelper.showError("Delete Copy Failed", ex.getMessage());
                }
            }
        });

        HBox addRow = new HBox(8, newCodeField, shelfField, addCopyBtn);
        HBox actionRow = new HBox(8, new Label("Change Status:"), statusBox, updateStatusBtn, deleteCopyBtn);
        VBox root = new VBox(12, addRow, copyTable, actionRow);
        root.setPadding(new Insets(16));
        VBox.setVgrow(copyTable, Priority.ALWAYS);

        Scene scene = new Scene(root, 560, 420);
        var css = getClass().getResource("/css/styles.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void showSuccess(String msg) {
        statusMessageLabel.getStyleClass().setAll("success-label");
        statusMessageLabel.setText(msg);
        statusMessageLabel.setVisible(true);
        statusMessageLabel.setManaged(true);
    }

    private void showError(String msg) {
        statusMessageLabel.getStyleClass().setAll("error-label");
        statusMessageLabel.setText(msg);
        statusMessageLabel.setVisible(true);
        statusMessageLabel.setManaged(true);
    }

    private void clearStatus() {
        statusMessageLabel.setVisible(false);
        statusMessageLabel.setManaged(false);
    }
}
