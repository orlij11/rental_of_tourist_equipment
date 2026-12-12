package ru.vsu.cs.ui.command;

public record Command(String name, String description, Runnable action) {
    public void execute() {
        action.run();
    }
}
