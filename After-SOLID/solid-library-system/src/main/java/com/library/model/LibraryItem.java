package com.library.model;

/**
 * Base abstraction for shared catalog metadata.
 * <p>
 * <b>After LSP Refactoring:</b> Does not declare {@code borrow(String)}. Only
 * borrowable subtypes implement {@link Borrowable}, so every {@link LibraryItem}
 * subtype satisfies its base contract without throwing {@code UnsupportedOperationException}.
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

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public boolean isReferenceOnly() { return referenceOnly; }
    public void setReferenceOnly(boolean referenceOnly) { this.referenceOnly = referenceOnly; }
}
