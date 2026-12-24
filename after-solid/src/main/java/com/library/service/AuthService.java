package com.library.service;

import com.library.database.DatabaseConnectionManager;
import com.library.model.User;
import com.library.repository.UserRepository;
import com.library.util.PasswordHasher;
import com.library.util.ValidationUtil;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Handles staff authentication and user account administration.
 * Intentionally depends directly on concrete {@link UserRepository} (initial DIP example).
 */
public class AuthService {

    private final UserRepository userRepository;

    public AuthService() {
        this(new UserRepository(new DatabaseConnectionManager()));
    }

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User authenticate(String username, String plainPassword) {
        ValidationUtil.requireNonBlank(username, "Username");
        ValidationUtil.requireNonBlank(plainPassword, "Password");

        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password.");
        }
        User user = userOpt.get();
        if (!user.isActive()) {
            throw new IllegalStateException("This user account is deactivated. Contact an administrator.");
        }
        if (!PasswordHasher.verify(plainPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username or password.");
        }
        return user;
    }

    public List<User> loadAllUsers() {
        return userRepository.findAll();
    }

    public Map<String, Integer> loadRoles() {
        return userRepository.findAllRoles();
    }

    public User createUser(String username, String plainPassword, String fullName, int roleId) {
        ValidationUtil.requireNonBlank(username, "Username");
        ValidationUtil.requireNonBlank(plainPassword, "Password");
        ValidationUtil.requireNonBlank(fullName, "Full name");
        if (plainPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        String hash = PasswordHasher.hash(plainPassword);
        return userRepository.createUser(username, hash, fullName, roleId);
    }

    public void setUserActive(int userId, boolean active) {
        userRepository.setActiveStatus(userId, active);
    }
}
