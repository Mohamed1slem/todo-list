package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;

/**
 * Concrete {@link Command} that adds a task to {@link TaskModel}.
 *
 * <p>On first execution, stores the assigned task (with its generated ID) and its insertion
 * index so that undoing deletes it and redoing restores the exact same task and ID.</p>
 */
public class AddTaskCommand implements Command {

    private final TaskModel model;
    private final Task draftTask;
    private Task addedTask;
    private int addedIndex = -1;

    public AddTaskCommand(TaskModel model, Task draftTask) {
        if (model == null || draftTask == null) {
            throw new IllegalArgumentException("Model and draft task cannot be null.");
        }
        this.model = model;
        this.draftTask = draftTask;
    }

    @Override
    public void execute() {
        if (addedTask == null) {
            addedTask = model.addTask(draftTask);
            addedIndex = model.indexOfTask(addedTask.getId());
        } else {
            model.restoreTaskAt(addedTask, addedIndex);
        }
    }

    @Override
    public void undo() {
        if (addedTask != null) {
            model.deleteTask(addedTask.getId());
        }
    }

    @Override
    public String getDescription() {
        Task target = (addedTask != null) ? addedTask : draftTask;
        String idPrefix = target.getId() > 0 ? "#" + target.getId() + " " : "";
        return "Add Task " + idPrefix + "\"" + target.getTitle() + "\"";
    }
}
