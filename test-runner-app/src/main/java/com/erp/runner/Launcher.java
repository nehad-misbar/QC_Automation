package com.erp.runner;

/**
 * Start point for IntelliJ (Run ▶ on this class): a main class that does not extend
 * Application lets JavaFX start from the classpath without module-path settings.
 */
public final class Launcher {
    public static void main(String[] args) {
        javafx.application.Application.launch(RunnerApp.class, args);
    }
}
