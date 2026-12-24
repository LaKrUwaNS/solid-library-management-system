package com.library.model;

/**
 * Represents an in-library reference book that cannot be checked out.
 * <p>
 * INTENTIONAL INITIAL LSP VIOLATION:
 * Subclassing {@link PhysicalBook} / {@link LibraryItem} and throwing
 * {@link UnsupportedOperationException} in {@link #borrow(String)} breaks
 * behavioral substitutability whenever callers treat all {@link LibraryItem} instances uniformly.
 */
public class ReferenceBook extends PhysicalBook {

    public ReferenceBook() {
        setReferenceOnly(true);
    }

    public ReferenceBook(PhysicalBook source) {
        super(source.getBookId(), source.getIsbn(), source.getTitle(),
                source.getAuthorId(), source.getAuthorName(), source.getPublisher(),
                source.getCategoryId(), source.getCategoryName(), source.getPublicationYear(),
                true, source.getTotalCopies(), source.getAvailableCopies(), source.getCreatedAt());
    }

    @Override
    public String borrow(String memberCode) {
        throw new UnsupportedOperationException(
                "Reference-only book '" + getTitle() + "' cannot be borrowed outside the library.");
    }
}
