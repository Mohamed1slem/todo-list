package com.todolist.model.export;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.TaskModel;
import com.todolist.model.storage.TaskStorage;
import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests verifying {@link CsvTaskExportAdapter} (Apache Commons CSV) and
 * {@link JsonTaskExportAdapter} (Google Gson) behind the {@link TaskExporter} target interface.
 */
class TaskExporterAdapterTest {

    @Test
    void csvAdapterEscapesCommasAndQuotesProperly() throws IOException {
        TaskModel model = new TaskModel(new TaskStorage());
        model.addTask(new Task.Builder("Fix \"login, auth\" bug")
                .description("Handle commas, quotes \"like this\", cleanly")
                .priority(Priority.HIGH)
                .dueDate("2026-12-10")
                .category("Backend")
                .tags(List.of("bug", "security"))
                .build());

        String csv = model.exportTasks(new CsvTaskExportAdapter());

        try (CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build()
                .parse(new StringReader(csv))) {
            List<CSVRecord> records = parser.getRecords();
            assertEquals(1, records.size());
            CSVRecord row = records.get(0);
            assertEquals("1", row.get("ID"));
            assertEquals("Fix \"login, auth\" bug", row.get("TITLE"));
            assertEquals("Handle commas, quotes \"like this\", cleanly", row.get("DESCRIPTION"));
            assertEquals("HIGH", row.get("PRIORITY"));
            assertEquals("2026-12-10", row.get("DUE_DATE"));
            assertEquals("Backend", row.get("CATEGORY"));
            assertEquals("bug; security", row.get("TAGS"));
            assertEquals("PENDING", row.get("STATUS"));
        }
    }

    @Test
    void jsonAdapterFormatsValidJsonAndAdaptersAreSwappable() throws IOException {
        TaskModel model = new TaskModel(new TaskStorage());
        model.addTask(new Task.Builder("JSON Export Test")
                .priority(Priority.LOW)
                .dueDate("2026-12-20")
                .tags(List.of("json", "gson"))
                .completed(true)
                .build());

        String json = model.exportTasks(new JsonTaskExportAdapter());
        Type listType = new TypeToken<List<Map<String, Object>>>() {}.getType();
        List<Map<String, Object>> parsed = new Gson().fromJson(json, listType);

        assertEquals(1, parsed.size());
        assertEquals("JSON Export Test", parsed.get(0).get("title"));
        assertEquals("LOW", parsed.get(0).get("priority"));
        assertEquals("2026-12-20", parsed.get(0).get("dueDate"));
        assertEquals("COMPLETED", parsed.get(0).get("status"));
    }

    @Test
    void exportTasksToFileWritesUtf8OutputOnDisk(@TempDir Path tempDir) throws IOException {
        TaskModel model = new TaskModel(new TaskStorage());
        model.addTask(new Task.Builder("Disk Export Check").build());

        Path csvFile = tempDir.resolve("out.csv");
        String content = model.exportTasksToFile(new CsvTaskExportAdapter(), csvFile);

        assertTrue(Files.exists(csvFile));
        assertEquals(content, Files.readString(csvFile));
    }
}
