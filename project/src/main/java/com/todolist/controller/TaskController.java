package com.todolist.controller;

import com.todolist.controller.command.AddTaskCommand;
import com.todolist.controller.command.CommandHistory;
import com.todolist.controller.command.DeleteTaskCommand;
import com.todolist.controller.command.EditTaskCommand;
import com.todolist.controller.command.ToggleTaskStatusCommand;
import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.TaskModel;
import com.todolist.model.export.CsvTaskExportAdapter;
import com.todolist.model.export.JsonTaskExportAdapter;
import com.todolist.model.export.TaskExporter;
import com.todolist.view.TaskView;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CONTROLLER layer of the MVC architecture.
 *
 * <p>Coordinates user interactions via the {@link TaskView} interface, constructs
 * validated tasks with {@link Task.Builder}, and executes reversible operations through
 * {@link CommandHistory}. State changes trigger automatic MVC Observer notifications
 * from {@link TaskModel} directly to subscribed views and observers, avoiding manual
 * refresh coupling in the Controller. Contains no direct console output calls and no
 * dependency on concrete view implementations.</p>
 */
public class TaskController {

    private final TaskModel model;
    private final TaskView view;
    private final CommandHistory history;
    private boolean running;

    public TaskController(TaskModel model, TaskView view, CommandHistory history) {
        if (model == null || view == null || history == null) {
            throw new IllegalArgumentException("Model, View, and CommandHistory cannot be null.");
        }
        this.model = model;
        this.view = view;
        this.history = history;
        this.running = true;
    }

    public void start() {
        view.displayWelcome(model.getStorageDescription());
        refreshView("CURRENT TO-DO LIST");

        while (running) {
            view.displayMenu(history.canUndo(), history.canRedo());
            String choice = view.promptString("").trim();

            switch (choice) {
                case "1" -> handleAddTask();
                case "2" -> handleEditTask();
                case "3" -> handleToggleTask();
                case "4" -> handleDeleteTask();
                case "5" -> refreshView("CURRENT TO-DO LIST");
                case "6" -> handleFilterTasks();
                case "7" -> handleUndo();
                case "8" -> handleRedo();
                case "9" -> view.displayHistory(history.getUndoHistory(), history.getRedoHistory());
                case "10" -> handleExportTasks();
                case "0" -> handleExit();
                default -> view.showError("Invalid choice. Please enter a number between 0 and 10.");
            }
        }
    }

    private void handleAddTask() {
        String title = view.promptString("Enter task title (required): ");
        String description = view.promptString("Enter description (optional, press Enter to skip): ");
        String priorityInput = view.promptString("Priority [1=LOW, 2=MEDIUM, 3=HIGH] (default MEDIUM): ");
        String dueDateInput = view.promptString("Due date YYYY-MM-DD (optional, press Enter to skip): ");
        String category = view.promptString("Category (optional, default 'General'): ");
        String tagsInput = view.promptString("Tags comma-separated (optional, e.g. mcldp, exam): ");

        try {
            Priority priority = priorityInput.trim().isEmpty()
                    ? Priority.MEDIUM
                    : Priority.fromString(priorityInput);

            Task.Builder builder = new Task.Builder(title)
                    .description(description)
                    .priority(priority)
                    .dueDate(dueDateInput)
                    .category(category);

            List<String> parsedTags = parseCommaSeparatedTags(tagsInput);
            if (!parsedTags.isEmpty()) {
                builder.tags(parsedTags);
            }

            Task draftTask = builder.build();
            AddTaskCommand command = new AddTaskCommand(model, draftTask);
            history.executeCommand(command);

            view.showMessage("Added: " + command.getDescription());
        } catch (IllegalArgumentException e) {
            view.showError(e.getMessage());
        }
    }

    private void handleEditTask() {
        int id = view.promptInt("Enter the Task ID to edit: ");
        Optional<Task> existingOpt = model.findTaskById(id);
        if (existingOpt.isEmpty()) {
            view.showError("Task with ID #" + id + " was not found.");
            return;
        }

        Task existing = existingOpt.get();
        view.showMessage("Editing Task #" + id + " (press Enter to keep current value, '-' to clear optional fields):");

        String titleInput = view.promptString("Title [" + existing.getTitle() + "]: ");
        String descInput = view.promptString("Description [" + existing.getDescription() + "]: ");
        String prioInput = view.promptString("Priority (LOW/MEDIUM/HIGH) [" + existing.getPriority() + "]: ");
        String dueCurrent = existing.getDueDate() != null ? existing.getDueDate().toString() : "None";
        String dueInput = view.promptString("Due date YYYY-MM-DD [" + dueCurrent + "]: ");
        String catInput = view.promptString("Category [" + existing.getCategory() + "]: ");
        String tagsCurrent = String.join(", ", existing.getTags());
        String tagsInput = view.promptString("Tags comma-separated [" + tagsCurrent + "]: ");

        try {
            Task.Builder builder = Task.Builder.from(existing);

            if (!titleInput.trim().isEmpty()) {
                builder.title(titleInput);
            }
            if ("-".equals(descInput.trim())) {
                builder.description("");
            } else if (!descInput.trim().isEmpty()) {
                builder.description(descInput);
            }
            if (!prioInput.trim().isEmpty()) {
                builder.priority(Priority.fromString(prioInput));
            }
            if ("-".equals(dueInput.trim())) {
                builder.dueDate((String) null);
            } else if (!dueInput.trim().isEmpty()) {
                builder.dueDate(dueInput);
            }
            if (!catInput.trim().isEmpty()) {
                builder.category(catInput);
            }
            if ("-".equals(tagsInput.trim())) {
                builder.tags(List.of());
            } else if (!tagsInput.trim().isEmpty()) {
                builder.tags(parseCommaSeparatedTags(tagsInput));
            }

            Task updatedTask = builder.build();
            EditTaskCommand command = new EditTaskCommand(model, updatedTask);
            history.executeCommand(command);

            view.showMessage("Updated: " + command.getDescription());
        } catch (IllegalArgumentException e) {
            view.showError(e.getMessage());
        }
    }

    private void handleToggleTask() {
        int id = view.promptInt("Enter the Task ID to toggle status: ");
        try {
            ToggleTaskStatusCommand command = new ToggleTaskStatusCommand(model, id);
            history.executeCommand(command);
            view.showMessage("Updated: " + command.getDescription());
        } catch (IllegalArgumentException e) {
            view.showError(e.getMessage());
        }
    }

    private void handleDeleteTask() {
        int id = view.promptInt("Enter the Task ID to delete: ");
        try {
            DeleteTaskCommand command = new DeleteTaskCommand(model, id);
            history.executeCommand(command);
            view.showMessage("Deleted: " + command.getDescription());
        } catch (IllegalArgumentException e) {
            view.showError(e.getMessage());
        }
    }

    private void handleFilterTasks() {
        String filterOption = view.promptString(
                "Filter by: 1=Pending | 2=Completed | 3=Priority | 4=Category: ").trim();
        try {
            switch (filterOption) {
                case "1" -> view.displayTasks(model.filterByStatus(false), "PENDING TASKS");
                case "2" -> view.displayTasks(model.filterByStatus(true), "COMPLETED TASKS");
                case "3" -> {
                    String prioStr = view.promptString("Enter priority (LOW / MEDIUM / HIGH): ");
                    Priority priority = Priority.fromString(prioStr);
                    view.displayTasks(model.filterByPriority(priority), "PRIORITY: " + priority);
                }
                case "4" -> {
                    String category = view.promptString("Enter category name: ");
                    view.displayTasks(model.filterByCategory(category), "CATEGORY: " + category.trim());
                }
                default -> view.showError("Invalid filter option.");
            }
        } catch (IllegalArgumentException e) {
            view.showError(e.getMessage());
        }
    }

    private void handleUndo() {
        Optional<String> undone = history.undo();
        if (undone.isPresent()) {
            view.showMessage("Undone: " + undone.get());
        } else {
            view.showMessage("Nothing to undo.");
        }
    }

    private void handleRedo() {
        Optional<String> redone = history.redo();
        if (redone.isPresent()) {
            view.showMessage("Redone: " + redone.get());
        } else {
            view.showMessage("Nothing to redo.");
        }
    }

    private void handleExportTasks() {
        String formatChoice = view.promptString("Export format: 1=CSV (Apache Commons CSV) | 2=JSON (Google Gson): ").trim();
        TaskExporter exporter;
        if ("1".equals(formatChoice)) {
            exporter = new CsvTaskExportAdapter();
        } else if ("2".equals(formatChoice)) {
            exporter = new JsonTaskExportAdapter();
        } else {
            view.showError("Invalid export format choice.");
            return;
        }

        Path outputPath = Path.of("tasks_export." + exporter.getFileExtension());
        try {
            String exportedData = model.exportTasksToFile(exporter, outputPath);
            view.displayExportResult(exporter.getFormatName(), exportedData, outputPath.toAbsolutePath().toString());
        } catch (IOException e) {
            view.showError("Export failed: " + e.getMessage());
        }
    }

    private void handleExit() {
        this.running = false;
        view.showMessage("Goodbye!");
    }

    private void refreshView(String header) {
        view.displayTasks(model.getAllTasks(), header);
    }

    private static List<String> parseCommaSeparatedTags(String rawInput) {
        List<String> tags = new ArrayList<>();
        if (rawInput == null || rawInput.trim().isEmpty()) {
            return tags;
        }
        for (String token : rawInput.split(",")) {
            if (!token.trim().isEmpty()) {
                tags.add(token.trim());
            }
        }
        return tags;
    }
}
