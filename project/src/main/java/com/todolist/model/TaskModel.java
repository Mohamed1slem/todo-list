package com.todolist.model;

import com.todolist.model.export.TaskExporter;
import com.todolist.model.observer.TaskEvent;
import com.todolist.model.observer.TaskObserver;
import com.todolist.model.observer.TaskSubject;
import com.todolist.model.storage.TaskStorage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Core of the MODEL layer.
 *
 * <p>Contains all task business logic, filtering, export delegation, command-receiver
 * operations (including restoring deleted tasks at their exact prior index for undo support),
 * and <b>Behavioral Pattern (Observer): Concrete Subject</b> notifications whenever task
 * state changes. Depends on NEITHER the Presentation NOR the Control layers.</p>
 */
public class TaskModel implements TaskSubject {

    private final TaskStorage storage;
    private final List<TaskObserver> observers = new ArrayList<>();
    private final List<RuntimeException> lastNotificationErrors = new ArrayList<>();

    public TaskModel(TaskStorage storage) {
        if (storage == null) {
            throw new IllegalArgumentException("TaskStorage cannot be null.");
        }
        this.storage = storage;
    }

    @Override
    public void addObserver(TaskObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException("TaskObserver cannot be null.");
        }
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void removeObserver(TaskObserver observer) {
        if (observer != null) {
            observers.remove(observer);
        }
    }

    @Override
    public void notifyObservers(TaskEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("TaskEvent cannot be null.");
        }
        lastNotificationErrors.clear();
        for (TaskObserver observer : new ArrayList<>(observers)) {
            try {
                observer.onTasksChanged(event);
            } catch (RuntimeException ex) {
                lastNotificationErrors.add(ex);
            }
        }
    }

    public int getObserverCount() {
        return observers.size();
    }

    public List<RuntimeException> getLastNotificationErrors() {
        return Collections.unmodifiableList(lastNotificationErrors);
    }

    /**
     * Adds a task to storage, assigning the next available unique ID if the draft task has ID 0.
     *
     * @param draftTask validated task built via {@link Task.Builder}
     * @return the persisted task with its assigned ID
     */
    public Task addTask(Task draftTask) {
        if (draftTask == null) {
            throw new IllegalArgumentException("Task cannot be null.");
        }
        Task taskToStore = draftTask;
        if (draftTask.getId() == 0) {
            int assignedId = storage.nextId();
            taskToStore = Task.Builder.from(draftTask)
                    .id(assignedId)
                    .build();
        }
        storage.add(taskToStore);
        notifyObservers(new TaskEvent(
                TaskEvent.EventType.ADDED,
                taskToStore,
                storage.findAll(),
                "Task #" + taskToStore.getId() + " added: \"" + taskToStore.getTitle() + "\""));
        return taskToStore;
    }

    /**
     * Restores a previously deleted task at a specific list index (used by Undo/Redo commands).
     *
     * @param task  task to restore
     * @param index original zero-based index (clamped safely to valid bounds)
     */
    public void restoreTaskAt(Task task, int index) {
        if (task == null) {
            throw new IllegalArgumentException("Task to restore cannot be null.");
        }
        storage.insertAt(task, index);
        notifyObservers(new TaskEvent(
                TaskEvent.EventType.RESTORED,
                task,
                storage.findAll(),
                "Task #" + task.getId() + " restored: \"" + task.getTitle() + "\""));
    }

    public Optional<Task> deleteTask(int taskId) {
        Optional<Task> removed = storage.deleteById(taskId);
        if (removed.isPresent()) {
            Task deleted = removed.get();
            notifyObservers(new TaskEvent(
                    TaskEvent.EventType.DELETED,
                    deleted,
                    storage.findAll(),
                    "Task #" + deleted.getId() + " deleted: \"" + deleted.getTitle() + "\""));
        }
        return removed;
    }

    public int indexOfTask(int taskId) {
        return storage.indexOf(taskId);
    }

    public boolean replaceTask(Task updatedTask) {
        boolean replaced = storage.replace(updatedTask);
        if (replaced) {
            notifyObservers(new TaskEvent(
                    TaskEvent.EventType.UPDATED,
                    updatedTask,
                    storage.findAll(),
                    "Task #" + updatedTask.getId() + " updated: \"" + updatedTask.getTitle() + "\""));
        }
        return replaced;
    }

    public Optional<Task> findTaskById(int taskId) {
        return storage.findById(taskId);
    }

    public List<Task> getAllTasks() {
        return storage.findAll();
    }

    public List<Task> filterByStatus(boolean completed) {
        List<Task> result = new ArrayList<>();
        for (Task task : storage.findAll()) {
            if (task.isCompleted() == completed) {
                result.add(task);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public List<Task> filterByPriority(Priority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Priority filter cannot be null.");
        }
        List<Task> result = new ArrayList<>();
        for (Task task : storage.findAll()) {
            if (task.getPriority() == priority) {
                result.add(task);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public List<Task> filterByCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category filter cannot be blank.");
        }
        String target = category.trim().toLowerCase();
        List<Task> result = new ArrayList<>();
        for (Task task : storage.findAll()) {
            if (task.getCategory().toLowerCase().equals(target)) {
                result.add(task);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public String exportTasks(TaskExporter exporter) throws IOException {
        if (exporter == null) {
            throw new IllegalArgumentException("TaskExporter cannot be null.");
        }
        return exporter.export(storage.findAll());
    }

    /**
     * Exports all tasks using the supplied adapter and writes the formatted output to disk.
     * Keeping file I/O here keeps persistence out of the Controller.
     *
     * @param exporter   adapter formatting the task list
     * @param outputPath destination file path
     * @return formatted exported text
     * @throws IOException if formatting or file writing fails
     */
    public String exportTasksToFile(TaskExporter exporter, Path outputPath) throws IOException {
        if (outputPath == null) {
            throw new IllegalArgumentException("Output path cannot be null.");
        }
        String exportedContent = exportTasks(exporter);
        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(outputPath, exportedContent, StandardCharsets.UTF_8);
        return exportedContent;
    }

    public String getStorageDescription() {
        return storage.describeLocation();
    }
}
