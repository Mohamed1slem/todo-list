package com.todolist.view;

import com.todolist.model.Task;
import com.todolist.model.observer.TaskEvent;
import com.todolist.model.observer.TaskObserver;
import java.util.List;
import java.util.Scanner;

/**
 * Console-based implementation of {@link TaskView} and {@link TaskObserver}.
 *
 * <p>Handles all terminal rendering and raw user input acquisition, and automatically
 * refreshes the displayed task list when notified by {@link com.todolist.model.TaskModel}.
 * Contains no business logic and no direct dependency on the Controller.</p>
 */
public class TaskConsoleView implements TaskView, TaskObserver {

    private final Scanner scanner;

    public TaskConsoleView() {
        this.scanner = new Scanner(System.in);
    }

    @Override
    public void onTasksChanged(TaskEvent event) {
        System.out.println("\n[OBSERVER -> VIEW] Model updated: " + event.getMessage());
        displayTasks(event.getSnapshot(), "CURRENT TO-DO LIST (AUTO-UPDATED)");
    }

    @Override
    public void displayWelcome(String storageDescription) {
        System.out.println("============================================================");
        System.out.println("  MCLDP Lab 01 - To-Do List (MVC | Builder, Adapter, Command, Observer)");
        System.out.println("  Storage: " + storageDescription);
        System.out.println("============================================================\n");
    }

    @Override
    public void displayMenu(boolean canUndo, boolean canRedo) {
        String undoHint = canUndo ? " [Available]" : " [Empty]";
        String redoHint = canRedo ? " [Available]" : " [Empty]";
        System.out.println("+---------------------------------------------------+");
        System.out.println("|                 TO-DO LIST MENU                   |");
        System.out.println("+---------------------------------------------------+");
        System.out.println("|  1. Add New Task                                  |");
        System.out.println("|  2. Edit Existing Task                            |");
        System.out.println("|  3. Toggle Task Complete / Pending                |");
        System.out.println("|  4. Delete Task                                   |");
        System.out.println("|  5. View All Tasks                                |");
        System.out.println("|  6. Filter Tasks (Status / Priority / Category)   |");
        System.out.printf("|  7. Undo Last Action%-29s |%n", undoHint);
        System.out.printf("|  8. Redo Last Undone Action%-22s |%n", redoHint);
        System.out.println("|  9. View Undo / Redo History                      |");
        System.out.println("| 10. Export Tasks (CSV or JSON via Adapter)        |");
        System.out.println("|  0. Exit                                          |");
        System.out.println("+---------------------------------------------------+");
        System.out.print("Choose an option (0-10): ");
    }

    @Override
    public void displayTasks(List<Task> tasks, String header) {
        System.out.println("\n========== " + header + " ==========");
        if (tasks.isEmpty()) {
            System.out.println("  (No tasks match this view.)");
        } else {
            for (Task task : tasks) {
                System.out.println("  " + task);
                if (!task.getDescription().isEmpty()) {
                    System.out.println("      Description: " + task.getDescription());
                }
            }
        }
        System.out.println("==========================================\n");
    }

    @Override
    public void displayHistory(List<String> undoEntries, List<String> redoEntries) {
        System.out.println("\n========== COMMAND HISTORY ==========");
        System.out.println("Undo Stack (most recent first):");
        if (undoEntries.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            for (int i = 0; i < undoEntries.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + undoEntries.get(i));
            }
        }
        System.out.println("Redo Stack (most recent first):");
        if (redoEntries.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            for (int i = 0; i < redoEntries.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + redoEntries.get(i));
            }
        }
        System.out.println("=====================================\n");
    }

    @Override
    public void displayExportResult(String formatName, String exportedContent, String savedPath) {
        System.out.println("\n================ EXPORTED " + formatName + " ================");
        System.out.print(exportedContent);
        if (!exportedContent.endsWith("\n")) {
            System.out.println();
        }
        System.out.println("======================================================");
        System.out.println("[INFO] Saved exported output to: " + savedPath + "\n");
    }

    @Override
    public void showMessage(String message) {
        System.out.println("[INFO] " + message);
    }

    @Override
    public void showError(String error) {
        System.out.println("[ERROR] " + error);
    }

    @Override
    public String promptString(String prompt) {
        if (!prompt.isEmpty()) {
            System.out.print(prompt);
        }
        return scanner.nextLine();
    }

    @Override
    public int promptInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine();
            try {
                return Integer.parseInt(input.trim());
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Please enter a valid integer.");
            }
        }
    }
}
