package com.todolist.model.export;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.todolist.model.Task;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>Structural Pattern (Adapter): JSON Adapter.</b>
 *
 * <p>Adapts the external Google Gson library ({@link Gson}) to the application's
 * {@link TaskExporter} target interface. Maps each {@link Task} (including {@code LocalDate}
 * values as ISO-8601 strings) into an ordered {@link Map} structure compatible with Gson
 * under Java 21 module encapsulation.</p>
 */
public class JsonTaskExportAdapter implements TaskExporter {

    private final Gson gson;

    public JsonTaskExportAdapter() {
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()
                .create();
    }

    @Override
    public String export(List<Task> tasks) {
        if (tasks == null) {
            throw new IllegalArgumentException("Tasks list cannot be null.");
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (Task task : tasks) {
            Map<String, Object> record = new LinkedHashMap<>();
            record.put("id", task.getId());
            record.put("title", task.getTitle());
            record.put("description", task.getDescription());
            record.put("priority", task.getPriority().name());
            record.put("dueDate", task.getDueDate() != null ? task.getDueDate().toString() : null);
            record.put("category", task.getCategory());
            record.put("tags", new ArrayList<>(task.getTags()));
            record.put("status", task.isCompleted() ? "COMPLETED" : "PENDING");
            records.add(record);
        }
        return gson.toJson(records);
    }

    @Override
    public String getFormatName() {
        return "JSON (Google Gson)";
    }

    @Override
    public String getFileExtension() {
        return "json";
    }
}
