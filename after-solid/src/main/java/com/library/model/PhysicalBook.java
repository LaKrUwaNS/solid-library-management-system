package com.library.model;

import java.time.LocalDateTime;

/**
 * Represents a standard borrowable physical book in the library catalog.
 * Implements {@link Borrowable} cleanly (LSP-compliant).
 */
public class PhysicalBook extends LibraryItem implements Borrowable {
    private String isbn;
    private int authorId;
    private String authorName;
    private String publisher;
    private int categoryId;
    private int publicationYear;
    private int totalCopies;
    private int availableCopies;
    private LocalDateTime createdAt;

    public PhysicalBook() {
    }

    public PhysicalBook(int bookId, String isbn, String title, int authorId, String authorName,
                        String publisher, int categoryId, String categoryName, int publicationYear,
                        boolean referenceOnly, int totalCopies, int availableCopies, LocalDateTime createdAt) {
        super(bookId, title, categoryName, referenceOnly);
        this.isbn = isbn;
        this.authorId = authorId;
        this.authorName = authorName;
        this.publisher = publisher;
        this.categoryId = categoryId;
        this.publicationYear = publicationYear;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.createdAt = createdAt;
    }

    @Override
    public boolean canBorrow() {
        return !isReferenceOnly() && availableCopies > 0;
    }

    @Override
    public String borrow(String memberCode) {
        if (!canBorrow()) {
            throw new IllegalStateException("No available borrowable copies for book: " + getTitle());
        }
        return "Book '" + getTitle() + "' authorized for loan to member " + memberCode;
    }

    public int getBookId() { return getItemId(); }
    public void setBookId(int bookId) { setItemId(bookId); }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public int getAuthorId() { return authorId; }
    public void setAuthorId(int authorId) { this.authorId = authorId; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public int getPublicationYear() { return publicationYear; }
    public void setPublicationYear(int publicationYear) { this.publicationYear = publicationYear; }

    public int getTotalCopies() { return totalCopies; }
    public void setTotalCopies(int totalCopies) { this.totalCopies = totalCopies; }

    public int getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return getTitle() + " (" + isbn + ")";
    }
}
