package com.library.model;

/**
 * LSP capability interface implemented only by library items that can genuinely be borrowed.
 */
public interface Borrowable {
    boolean canBorrow();

    String borrow(String memberCode);
}
