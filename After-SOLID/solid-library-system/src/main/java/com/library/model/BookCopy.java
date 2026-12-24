package com.library.model;

import java.time.LocalDate;

public class BookCopy {
    private int copyId;
    private int bookId;
    private String bookTitle;
    private String isbn;
    private String copyCode;
    private String status;
    private String shelfLocation;
    private LocalDate acquiredDate;
    private boolean referenceOnly;

    public BookCopy() {
    }

    public int getCopyId() { return copyId; }
    public void setCopyId(int copyId) { this.copyId = copyId; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getCopyCode() { return copyCode; }
    public void setCopyCode(String copyCode) { this.copyCode = copyCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getShelfLocation() { return shelfLocation; }
    public void setShelfLocation(String shelfLocation) { this.shelfLocation = shelfLocation; }

    public LocalDate getAcquiredDate() { return acquiredDate; }
    public void setAcquiredDate(LocalDate acquiredDate) { this.acquiredDate = acquiredDate; }

    public boolean isReferenceOnly() { return referenceOnly; }
    public void setReferenceOnly(boolean referenceOnly) { this.referenceOnly = referenceOnly; }

    @Override
    public String toString() {
        return copyCode + " - " + bookTitle + (referenceOnly ? " [REF]" : "");
    }
}
