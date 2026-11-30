package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;
import java.util.Optional;

/**
 * Concrete {@link Command} that deletes a task by ID and remembers both the deleted
 * {@link Task} snapshot and its exact original list position for faithful undo restoration.
 */
public class DeleteTaskCommand implements Command {

    private final TaskModel model;
    private final int taskId;
    private Task deletedTask;
    private int originalIndex = -1;

    public DeleteTaskCommand(TaskModel model, int taskId) {
        if (model == null) {
            throw new IllegalArgumentException("Model cannot be null.");
        }
        this.model = model;
        this.taskId = taskId;
    }

    @Override
    public void execute() {
        int index = model.indexOfTask(taskId);
        Optional<Task> removed = model.deleteTask(taskId);
        if (removed.isEmpty() || index < 0) {
            throw new IllegalArgumentException("Task with ID #" + taskId + " was not found.");
        }
        this.deletedTask = removed.get();
        this.originalIndex = index;
    }

    @Override
    public void undo() {
        if (deletedTask != null) {
            model.restoreTaskAt(deletedTask, originalIndex);
        }
    }

    @Override
    public String getDescription() {
        if (deletedTask != null) {
            return "Delete Task #" + taskId + " \"" + deletedTask.getTitle() + "\"";
        }
        return "Delete Task #" + taskId;
    }
}
