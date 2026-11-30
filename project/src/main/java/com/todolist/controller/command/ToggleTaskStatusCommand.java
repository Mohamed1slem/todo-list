package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;

/**
 * Concrete {@link Command} that toggles a task's completion status between pending and completed.
 */
public class ToggleTaskStatusCommand implements Command {

    private final TaskModel model;
    private final int taskId;
    private Task previousTask;
    private Task toggledTask;

    public ToggleTaskStatusCommand(TaskModel model, int taskId) {
        if (model == null) {
            throw new IllegalArgumentException("Model cannot be null.");
        }
        this.model = model;
        this.taskId = taskId;
    }

    @Override
    public void execute() {
        if (previousTask == null) {
            previousTask = model.findTaskById(taskId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Task with ID #" + taskId + " was not found."));
            toggledTask = Task.Builder.from(previousTask)
                    .completed(!previousTask.isCompleted())
                    .build();
        }
        if (!model.replaceTask(toggledTask)) {
            throw new IllegalStateException("Failed to toggle task #" + taskId + ".");
        }
    }

    @Override
    public void undo() {
        if (previousTask != null) {
            model.replaceTask(previousTask);
        }
    }

    @Override
    public String getDescription() {
        if (toggledTask != null) {
            String targetStatus = toggledTask.isCompleted() ? "COMPLETED" : "PENDING";
            return "Toggle Task #" + taskId + " -> " + targetStatus;
        }
        return "Toggle Task #" + taskId;
    }
}
