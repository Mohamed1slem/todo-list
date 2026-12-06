package com.todolist.model.observer;

import com.todolist.model.Task;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * <b>Behavioral Pattern (Observer): Event Payload.</b>
 *
 * <p>Immutable event broadcast by a {@link TaskSubject} ({@link com.todolist.model.TaskModel})
 * to all registered {@link TaskObserver} instances whenever the task list changes.</p>
 */
public final class TaskEvent {

    public enum EventType {
        ADDED,
        UPDATED,
        DELETED,
        RESTORED
    }

    private static final DateTimeFormatter LOG_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final EventType type;
    private final Instant timestamp;
    private final Task affectedTask;
    private final List<Task> snapshot;
    private final String message;

    public TaskEvent(EventType type, Task affectedTask, List<Task> snapshot, String message) {
        if (type == null) {
            throw new IllegalArgumentException("EventType cannot be null.");
        }
        if (snapshot == null) {
            throw new IllegalArgumentException("Task snapshot cannot be null.");
        }
        this.type = type;
        this.timestamp = Instant.now();
        this.affectedTask = affectedTask;
        this.snapshot = Collections.unmodifiableList(snapshot);
        this.message = (message == null) ? "" : message;
    }

    public EventType getType() {
        return type;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Task getAffectedTask() {
        return affectedTask;
    }

    public List<Task> getSnapshot() {
        return snapshot;
    }

    public String getMessage() {
        return message;
    }

    public String formatLogLine() {
        return String.format("[%s] [%s] %s (Total tasks: %d)",
                LOG_TIME_FORMAT.format(timestamp), type.name(), message, snapshot.size());
    }
}
