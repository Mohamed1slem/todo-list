package com.todolist.model.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.todolist.model.Priority;
import com.todolist.model.Task;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Storage component for the Model layer.
 *
 * <p>Instantiated explicitly (e.g., once in {@code Main} or per unit test) and passed into
 * {@link com.todolist.model.TaskModel} via constructor injection, avoiding hidden global state.
 * Supports both pure in-memory operation and JSON file persistence.</p>
 */
public class TaskStorage {

    private static final Type STORAGE_MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private final List<Task> tasks;
    private final Path storageFile;
    private final Gson gson;
    private int idCounter = 1;

    /**
     * Creates an in-memory storage instance (ideal for isolated unit tests).
     */
    public TaskStorage() {
        this.tasks = new ArrayList<>();
        this.storageFile = null;
        this.gson = null;
    }

    /**
     * Creates a file-backed storage instance that loads existing tasks on startup
     * and persists every mutation to the given JSON file.
     *
     * @param storageFile path to the JSON persistence file
     */
    public TaskStorage(Path storageFile) {
        if (storageFile == null) {
            throw new IllegalArgumentException("Storage file path cannot be null.");
        }
        this.tasks = new ArrayList<>();
        this.storageFile = storageFile;
        this.gson = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
        loadFromFile();
    }

    public int nextId() {
        int id = idCounter++;
        persistIfConfigured();
        return id;
    }

    public void add(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null.");
        }
        tasks.add(task);
        if (task.getId() >= idCounter) {
            idCounter = task.getId() + 1;
        }
        persistIfConfigured();
    }

    public void insertAt(Task task, int index) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null.");
        }
        int clampedIndex = Math.max(0, Math.min(index, tasks.size()));
        tasks.add(clampedIndex, task);
        if (task.getId() >= idCounter) {
            idCounter = task.getId() + 1;
        }
        persistIfConfigured();
    }

    public boolean replace(Task updatedTask) {
        if (updatedTask == null) {
            throw new IllegalArgumentException("Updated task cannot be null.");
        }
        int idx = indexOf(updatedTask.getId());
        if (idx < 0) {
            return false;
        }
        tasks.set(idx, updatedTask);
        persistIfConfigured();
        return true;
    }

    public Optional<Task> deleteById(int taskId) {
        int idx = indexOf(taskId);
        if (idx < 0) {
            return Optional.empty();
        }
        Task removed = tasks.remove(idx);
        persistIfConfigured();
        return Optional.of(removed);
    }

    public Optional<Task> findById(int taskId) {
        for (Task task : tasks) {
            if (task.getId() == taskId) {
                return Optional.of(task);
            }
        }
        return Optional.empty();
    }

    public int indexOf(int taskId) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId() == taskId) {
                return i;
            }
        }
        return -1;
    }

    public List<Task> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(tasks));
    }

    public int size() {
        return tasks.size();
    }

    public String describeLocation() {
        return storageFile != null
                ? "JSON file (" + storageFile.toAbsolutePath() + ")"
                : "In-memory storage";
    }

    @SuppressWarnings("unchecked")
    private void loadFromFile() {
        if (!Files.exists(storageFile)) {
            return;
        }
        try {
            String rawJson = Files.readString(storageFile, StandardCharsets.UTF_8);
            if (rawJson.trim().isEmpty()) {
                return;
            }
            Map<String, Object> root = gson.fromJson(rawJson, STORAGE_MAP_TYPE);
            if (root == null) {
                return;
            }
            int maxSeenId = 0;
            Object rawTasksObj = root.get("tasks");
            if (rawTasksObj instanceof List<?> rawList) {
                for (Object item : rawList) {
                    if (item instanceof Map<?, ?> mapItem) {
                        Task loaded = mapToTask((Map<String, Object>) mapItem);
                        tasks.add(loaded);
                        if (loaded.getId() > maxSeenId) {
                            maxSeenId = loaded.getId();
                        }
                    }
                }
            }
            Object nextIdObj = root.get("nextId");
            if (nextIdObj instanceof Number num) {
                idCounter = Math.max(num.intValue(), maxSeenId + 1);
            } else {
                idCounter = maxSeenId + 1;
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load tasks from file: " + storageFile, e);
        }
    }

    private void persistIfConfigured() {
        if (storageFile == null) {
            return;
        }
        try {
            Path parent = storageFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<Map<String, Object>> serializedTasks = new ArrayList<>();
            for (Task task : tasks) {
                serializedTasks.add(taskToMap(task));
            }
            Map<String, Object> root = new LinkedHashMap<>();
            root.put("nextId", idCounter);
            root.put("tasks", serializedTasks);
            Files.writeString(storageFile, gson.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save tasks to file: " + storageFile, e);
        }
    }

    private static Map<String, Object> taskToMap(Task task) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", task.getId());
        map.put("title", task.getTitle());
        map.put("description", task.getDescription());
        map.put("priority", task.getPriority().name());
        map.put("dueDate", task.getDueDate() != null ? task.getDueDate().toString() : null);
        map.put("category", task.getCategory());
        map.put("tags", new ArrayList<>(task.getTags()));
        map.put("completed", task.isCompleted());
        return map;
    }

    @SuppressWarnings("unchecked")
    private static Task mapToTask(Map<String, Object> map) {
        int id = map.get("id") instanceof Number num ? num.intValue() : 0;
        String title = (String) map.get("title");
        String description = (String) map.getOrDefault("description", "");
        String priorityStr = (String) map.getOrDefault("priority", "MEDIUM");
        String dueDateStr = (String) map.get("dueDate");
        String category = (String) map.getOrDefault("category", "General");
        boolean completed = Boolean.TRUE.equals(map.get("completed"));

        Task.Builder builder = new Task.Builder(title)
                .id(id)
                .description(description)
                .priority(Priority.fromString(priorityStr))
                .dueDate(dueDateStr)
                .category(category)
                .completed(completed);

        Object rawTags = map.get("tags");
        if (rawTags instanceof List<?> tagList) {
            List<String> tags = new ArrayList<>();
            for (Object t : tagList) {
                if (t != null) {
                    tags.add(t.toString());
                }
            }
            builder.tags(tags);
        }
        return builder.build();
    }
}
