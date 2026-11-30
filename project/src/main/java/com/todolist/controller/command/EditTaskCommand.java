package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;

/**
 * Concrete {@link Command} that replaces an existing task with an edited immutable snapshot
 * while retaining the original snapshot for undo.
 */
public class EditTaskCommand implements Command {

    private final TaskModel model;
    private final int taskId;
    private final Task updatedTask;
    private Task previousTask;

    public EditTaskCommand(TaskModel model, Task updatedTask) {
        if (model == null || updatedTask == null) {
            throw new IllegalArgumentException("Model and updated task cannot be null.");
        }
        this.model = model;
        this.taskId = updatedTask.getId();
        this.updatedTask = updatedTask;
    }

    @Override
    public void execute() {
        if (previousTask == null) {
            previousTask = model.findTaskById(taskId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Task with ID #" + taskId + " was not found."));
        }
        if (!model.replaceTask(updatedTask)) {
            throw new IllegalStateException("Failed to update task #" + taskId + ".");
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
        return "Edit Task #" + taskId + " \"" + updatedTask.getTitle() + "\"";
    }
}
