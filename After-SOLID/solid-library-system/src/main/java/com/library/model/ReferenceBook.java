package com.library.model;

/**
 * Represents an in-library reference book that cannot be checked out.
 * <p>
 * <b>After LSP Refactoring:</b> Extends {@link LibraryItem} directly and does
 * <i>not</i> implement {@link Borrowable}, eliminating the {@code UnsupportedOperationException}
 * substitution violation from the Before-SOLID hierarchy.
 */
public class ReferenceBook extends LibraryItem {

    private final String isbn;
    private final String authorName;
    private final String publisher;
    private final int publicationYear;

    public ReferenceBook(int itemId, String isbn, String title, String authorName,
                         String publisher, String categoryName, int publicationYear) {
        super(itemId, title, categoryName, true);
        this.isbn = isbn;
        this.authorName = authorName;
        this.publisher = publisher;
        this.publicationYear = publicationYear;
    }

    public ReferenceBook(PhysicalBook source) {
        this(source.getBookId(), source.getIsbn(), source.getTitle(),
                source.getAuthorName(), source.getPublisher(),
                source.getCategoryName(), source.getPublicationYear());
    }

    public String getIsbn() { return isbn; }
    public String getAuthorName() { return authorName; }
    public String getPublisher() { return publisher; }
    public int getPublicationYear() { return publicationYear; }
}
