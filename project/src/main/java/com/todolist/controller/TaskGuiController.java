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
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * MVC Controller for the multi-window Swing GUI.
 *
 * <p>Translates GUI actions into validated {@link Task.Builder} objects, reversible
 * {@link com.todolist.controller.command.Command} executions via {@link CommandHistory},
 * and {@link TaskExporter} adapter calls. Never manually refreshes any Swing window:
 * all subscribed windows and the persistent audit logger update automatically through
 * {@link TaskModel}'s Observer broadcasts.</p>
 */
public class TaskGuiController {

    private final TaskModel model;
    private final CommandHistory history;

    public TaskGuiController(TaskModel model, CommandHistory history) {
        if (model == null || history == null) {
            throw new IllegalArgumentException("Model and CommandHistory cannot be null.");
        }
        this.model = model;
        this.history = history;
    }

    public List<Task> getAllTasks() {
        return model.getAllTasks();
    }

    public List<Task> filterByStatus(boolean completed) {
        return model.filterByStatus(completed);
    }

    public List<Task> filterByPriority(Priority priority) {
        return model.filterByPriority(priority);
    }

    public Optional<Task> findTaskById(int taskId) {
        return model.findTaskById(taskId);
    }

    public void addTask(String title, String description, Priority priority,
                        String dueDateIso, String category, String rawTags) {
        Task.Builder builder = new Task.Builder(title)
                .description(description)
                .priority(priority)
                .dueDate(dueDateIso)
                .category(category);

        List<String> tags = parseTags(rawTags);
        if (!tags.isEmpty()) {
            builder.tags(tags);
        }

        Task draft = builder.build();
        history.executeCommand(new AddTaskCommand(model, draft));
    }

    public void editTask(int taskId, String title, String description, Priority priority,
                         String dueDateIso, String category, String rawTags) {
        Task existing = model.findTaskById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task #" + taskId + " not found."));

        Task updated = Task.Builder.from(existing)
                .title(title)
                .description(description)
                .priority(priority)
                .dueDate(dueDateIso)
                .category(category)
                .tags(parseTags(rawTags))
                .build();

        history.executeCommand(new EditTaskCommand(model, updated));
    }

    public void toggleTaskStatus(int taskId) {
        history.executeCommand(new ToggleTaskStatusCommand(model, taskId));
    }

    public void deleteTask(int taskId) {
        history.executeCommand(new DeleteTaskCommand(model, taskId));
    }

    public Optional<String> undo() {
        return history.undo();
    }

    public Optional<String> redo() {
        return history.redo();
    }

    public boolean canUndo() {
        return history.canUndo();
    }

    public boolean canRedo() {
        return history.canRedo();
    }

    public Path exportToCsv() throws IOException {
        TaskExporter exporter = new CsvTaskExportAdapter();
        Path outputPath = Path.of("tasks_export." + exporter.getFileExtension());
        model.exportTasksToFile(exporter, outputPath);
        return outputPath.toAbsolutePath();
    }

    public Path exportToJson() throws IOException {
        TaskExporter exporter = new JsonTaskExportAdapter();
        Path outputPath = Path.of("tasks_export." + exporter.getFileExtension());
        model.exportTasksToFile(exporter, outputPath);
        return outputPath.toAbsolutePath();
    }

    public String getStorageDescription() {
        return model.getStorageDescription();
    }

    private static List<String> parseTags(String rawTags) {
        List<String> tags = new ArrayList<>();
        if (rawTags == null || rawTags.trim().isEmpty()) {
            return tags;
        }
        for (String token : rawTags.split(",")) {
            if (!token.trim().isEmpty()) {
                tags.add(token.trim());
            }
        }
        return tags;
    }
}
