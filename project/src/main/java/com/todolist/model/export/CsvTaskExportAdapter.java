package com.todolist.model.export;

import com.todolist.model.Task;
import java.io.IOException;
import java.io.StringWriter;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

/**
 * <b>Structural Pattern (Adapter): CSV Adapter.</b>
 *
 * <p>Adapts the external Apache Commons CSV library ({@link CSVPrinter} and {@link CSVFormat})
 * to the application's {@link TaskExporter} target interface. Because Apache Commons CSV works
 * with raw record arrays and knows nothing about {@link Task}, this adapter translates each
 * domain entity into CSV columns while relying on the library for RFC 4180 escaping of commas,
 * quotes, and newlines.</p>
 */
public class CsvTaskExportAdapter implements TaskExporter {

    private static final String[] HEADERS = {
        "ID", "TITLE", "DESCRIPTION", "PRIORITY", "DUE_DATE", "CATEGORY", "TAGS", "STATUS"
    };

    private final CSVFormat csvFormat;

    public CsvTaskExportAdapter() {
        this.csvFormat = CSVFormat.DEFAULT.builder()
                .setHeader(HEADERS)
                .build();
    }

    @Override
    public String export(List<Task> tasks) throws IOException {
        if (tasks == null) {
            throw new IllegalArgumentException("Tasks list cannot be null.");
        }
        StringWriter out = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(out, csvFormat)) {
            for (Task task : tasks) {
                printer.printRecord(
                        task.getId(),
                        task.getTitle(),
                        task.getDescription(),
                        task.getPriority().name(),
                        task.getDueDate() != null ? task.getDueDate().toString() : "",
                        task.getCategory(),
                        String.join("; ", task.getTags()),
                        task.isCompleted() ? "COMPLETED" : "PENDING"
                );
            }
        }
        return out.toString();
    }

    @Override
    public String getFormatName() {
        return "CSV (Apache Commons CSV)";
    }

    @Override
    public String getFileExtension() {
        return "csv";
    }
}
