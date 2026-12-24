package com.library.service.contracts;

import com.library.model.Author;
import com.library.model.BookCopy;
import com.library.model.Category;
import com.library.model.PhysicalBook;

import java.util.List;

/**
 * ISP-compliant contract dedicated strictly to catalog and copy operations.
 */
public interface CatalogOperations {
    List<PhysicalBook> searchBooks(String keyword, Integer categoryId);

    List<Category> loadCategories();

    List<Author> loadAuthors();

    String generateUniqueIsbn(String prefix);

    int registerBook(PhysicalBook book, String authorName, String categoryName, int initialCopies);

    void updateBook(PhysicalBook book, String authorName, String categoryName);

    void deleteBook(int bookId);

    List<BookCopy> loadCopiesForBook(int bookId);

    List<BookCopy> loadAvailableCopies();

    void addCopy(int bookId, String copyCode, String shelfLocation);

    void updateCopyStatus(int copyId, String status, String shelfLocation);

    void deleteCopy(int copyId);
}
