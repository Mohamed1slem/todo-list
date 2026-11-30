package com.todolist.view;

import com.todolist.model.Task;
import java.util.List;

/**
 * Abstraction for the View layer in the MVC architecture.
 *
 * <p>{@link com.todolist.controller.TaskController} depends solely on this interface
 * rather than {@link TaskConsoleView}, allowing the console UI to be swapped (e.g., for
 * a JavaFX or test view) without modifying the Controller or Model.</p>
 */
public interface TaskView {

    void displayWelcome(String storageDescription);

    void displayMenu(boolean canUndo, boolean canRedo);

    void displayTasks(List<Task> tasks, String header);

    void displayHistory(List<String> undoEntries, List<String> redoEntries);

    void displayExportResult(String formatName, String exportedContent, String savedPath);

    void showMessage(String message);

    void showError(String error);

    String promptString(String prompt);

    int promptInt(String prompt);
}
