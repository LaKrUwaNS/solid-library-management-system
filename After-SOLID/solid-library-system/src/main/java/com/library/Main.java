package com.library;

import javafx.application.Application;

/**
 * Application entry point delegating to {@link LibraryApp}.
 * Kept separate from {@link Application} so the application launches cleanly
 * from both IntelliJ IDEA and {@code mvn javafx:run}.
 */
public class Main {
    public static void main(String[] args) {
        Application.launch(LibraryApp.class, args);
    }
}
