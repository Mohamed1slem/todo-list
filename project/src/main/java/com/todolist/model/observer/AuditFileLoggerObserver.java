package com.todolist.model.observer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * <b>Behavioral Pattern (Observer): Persistent Audit File Logger Observer.</b>
 *
 * <p>Resides in the Model layer and subscribes to {@link TaskSubject}. Every time
 * {@link com.todolist.model.TaskModel} broadcasts a {@link TaskEvent}, this observer
 * appends a timestamped audit entry to a persistent log file on disk (e.g. {@code task_audit.log})
 * without requiring the Model or Controller to know about audit logging.</p>
 */
public class AuditFileLoggerObserver implements TaskObserver {

    private final Path logFilePath;
    private final List<String> recordedEntries = new ArrayList<>();
    private String lastError;

    public AuditFileLoggerObserver(Path logFilePath) {
        if (logFilePath == null) {
            throw new IllegalArgumentException("Audit log file path cannot be null.");
        }
        this.logFilePath = logFilePath;
    }

    @Override
    public void onTasksChanged(TaskEvent event) {
        if (event == null) {
            return;
        }
        String line = event.formatLogLine();
        recordedEntries.add(line);
        try {
            Path parent = logFilePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(
                    logFilePath,
                    line + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
            this.lastError = null;
        } catch (IOException e) {
            this.lastError = "Failed to write audit log: " + e.getMessage();
        }
    }

    public Path getLogFilePath() {
        return logFilePath;
    }

    public List<String> getRecordedEntries() {
        return Collections.unmodifiableList(recordedEntries);
    }

    public String getLastError() {
        return lastError;
    }
}
