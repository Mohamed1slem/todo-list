package com.todolist.view;

import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.observer.TaskEvent;
import com.todolist.model.observer.TaskObserver;
import java.util.List;

/**
 * <b>Behavioral Pattern (Observer): Second Concrete Observer.</b>
 *
 * <p>Automatically computes and displays live task summary statistics whenever the
 * observed {@link com.todolist.model.TaskModel} notifies subscribers of a state change.
 * Demonstrates one-to-many Observer broadcasting alongside {@link TaskConsoleView}.</p>
 */
public class TaskStatsObserver implements TaskObserver {

    private final boolean printToConsole;
    private int totalTasks;
    private int completedTasks;
    private int pendingTasks;
    private int highPriorityTasks;
    private String lastSummary = "Total: 0 | Completed: 0 | Pending: 0 | High Priority: 0";

    public TaskStatsObserver() {
        this(true);
    }

    public TaskStatsObserver(boolean printToConsole) {
        this.printToConsole = printToConsole;
    }

    @Override
    public void onTasksChanged(TaskEvent event) {
        List<Task> tasks = event.getSnapshot();
        int total = tasks.size();
        int completed = 0;
        int highPriority = 0;
        for (Task task : tasks) {
            if (task.isCompleted()) {
                completed++;
            }
            if (task.getPriority() == Priority.HIGH) {
                highPriority++;
            }
        }
        this.totalTasks = total;
        this.completedTasks = completed;
        this.pendingTasks = total - completed;
        this.highPriorityTasks = highPriority;
        this.lastSummary = String.format(
                "Total: %d | Completed: %d | Pending: %d | High Priority: %d",
                totalTasks, completedTasks, pendingTasks, highPriorityTasks);

        if (printToConsole) {
            System.out.println("[OBSERVER -> STATS] " + lastSummary + "\n");
        }
    }

    public int getTotalTasks() {
        return totalTasks;
    }

    public int getCompletedTasks() {
        return completedTasks;
    }

    public int getPendingTasks() {
        return pendingTasks;
    }

    public int getHighPriorityTasks() {
        return highPriorityTasks;
    }

    public String getLastSummary() {
        return lastSummary;
    }
}
