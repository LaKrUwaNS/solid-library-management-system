package com.library.model;

/**
 * Base class for catalog items.
 * <p>
 * INTENTIONAL INITIAL LSP VIOLATION:
 * Declares {@link #borrow(String)} for all items, assuming every {@code LibraryItem}
 * can be borrowed. {@link ReferenceBook} extends this class and throws
 * {@link UnsupportedOperationException}, violating the Liskov Substitution Principle.
 */
public abstract class LibraryItem {
    private int itemId;
    private String title;
    private String categoryName;
    private boolean referenceOnly;

    protected LibraryItem() {
    }

    protected LibraryItem(int itemId, String title, String categoryName, boolean referenceOnly) {
        this.itemId = itemId;
        this.title = title;
        this.categoryName = categoryName;
        this.referenceOnly = referenceOnly;
    }

    /**
     * Initiates borrowing validation for this item.
     * Subclasses that cannot be circulated break this contract in the initial design.
     */
    public abstract String borrow(String memberCode);

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public boolean isReferenceOnly() { return referenceOnly; }
    public void setReferenceOnly(boolean referenceOnly) { this.referenceOnly = referenceOnly; }
}
