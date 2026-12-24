package com.library.util;

import com.library.model.User;

/**
 * Holds the authenticated user for the current desktop session.
 */
public final class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();
    private User currentUser;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.getRoleName());
    }

    public Integer getCurrentUserId() {
        return currentUser != null ? currentUser.getUserId() : null;
    }

    public void logout() {
        this.currentUser = null;
    }
}
