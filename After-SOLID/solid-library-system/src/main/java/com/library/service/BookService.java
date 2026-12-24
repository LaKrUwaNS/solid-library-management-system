package com.library.service;

import com.library.model.Author;
import com.library.model.BookCopy;
import com.library.model.Category;
import com.library.model.PhysicalBook;
import com.library.repository.BookRepository;
import com.library.service.contracts.CatalogOperations;
import com.library.util.IsbnUtil;
import com.library.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;

/**
 * SRP service dedicated solely to book catalog and physical copy operations.
 */
public class BookService implements CatalogOperations {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    @Override
    public List<PhysicalBook> searchBooks(String keyword, Integer categoryId) {
        return bookRepository.searchBooks(keyword, categoryId);
    }

    @Override
    public List<Category> loadCategories() {
        return bookRepository.findAllCategories();
    }

    @Override
    public List<Author> loadAuthors() {
        return bookRepository.findAllAuthors();
    }

    @Override
    public String generateUniqueIsbn(String prefix) {
        return IsbnUtil.generateUniqueIsbn13(prefix, candidate -> bookRepository.existsByIsbn(candidate, null));
    }

    @Override
    public int registerBook(PhysicalBook book, String authorName, String categoryName, int initialCopies) {
        validateBookInput(book, authorName, categoryName, null);
        if (initialCopies < 1 || initialCopies > 100) {
            throw new IllegalArgumentException("Initial copies must be between 1 and 100.");
        }
        return bookRepository.createBookWithInitialCopies(book, authorName, categoryName, initialCopies);
    }

    @Override
    public void updateBook(PhysicalBook book, String authorName, String categoryName) {
        if (book.getBookId() <= 0) {
            throw new IllegalArgumentException("Valid book ID is required.");
        }
        validateBookInput(book, authorName, categoryName, book.getBookId());
        bookRepository.updateBook(book, authorName, categoryName);
    }

    @Override
    public void deleteBook(int bookId) {
        if (bookId <= 0) {
            throw new IllegalArgumentException("Valid book ID is required.");
        }
        bookRepository.deleteBook(bookId);
    }

    @Override
    public List<BookCopy> loadCopiesForBook(int bookId) {
        return bookRepository.findCopiesByBookId(bookId);
    }

    @Override
    public List<BookCopy> loadAvailableCopies() {
        return bookRepository.findAvailableCopiesForBorrowing();
    }

    @Override
    public void addCopy(int bookId, String copyCode, String shelfLocation) {
        ValidationUtil.requireNonBlank(copyCode, "Copy code");
        bookRepository.addCopy(bookId, copyCode, shelfLocation);
    }

    @Override
    public void updateCopyStatus(int copyId, String status, String shelfLocation) {
        ValidationUtil.requireNonBlank(status, "Copy status");
        bookRepository.updateCopyStatus(copyId, status, shelfLocation);
    }

    @Override
    public void deleteCopy(int copyId) {
        bookRepository.deleteCopy(copyId);
    }

    private void validateBookInput(PhysicalBook book, String authorName, String categoryName, Integer excludeBookId) {
        if (book == null) {
            throw new IllegalArgumentException("Book details are required.");
        }
        ValidationUtil.requireNonBlank(book.getTitle(), "Book title");
        String isbnError = IsbnUtil.validateWithMessage(book.getIsbn());
        if (isbnError != null) {
            throw new IllegalArgumentException(isbnError);
        }
        if (bookRepository.existsByIsbn(book.getIsbn(), excludeBookId)) {
            throw new IllegalArgumentException("A book with this ISBN already exists in the catalog.");
        }
        ValidationUtil.requireNonBlank(authorName, "Author");
        ValidationUtil.requireNonBlank(book.getPublisher(), "Publisher");
        ValidationUtil.requireNonBlank(categoryName, "Category");
        if (book.getPublicationYear() < 1450 || book.getPublicationYear() > LocalDate.now().getYear() + 1) {
            throw new IllegalArgumentException("Publication year is out of valid range.");
        }
    }
}
