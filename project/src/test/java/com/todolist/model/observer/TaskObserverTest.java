package com.todolist.model.observer;

import com.todolist.controller.command.AddTaskCommand;
import com.todolist.controller.command.CommandHistory;
import com.todolist.controller.command.DeleteTaskCommand;
import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.TaskModel;
import com.todolist.model.storage.TaskStorage;
import com.todolist.view.TaskStatsObserver;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests verifying the Behavioral Observer pattern across {@link TaskModel},
 * {@link TaskSubject}, {@link TaskObserver}, {@link TaskEvent},
 * {@link AuditFileLoggerObserver}, and {@link TaskStatsObserver}.
 */
class TaskObserverTest {

    private static final class RecordingObserver implements TaskObserver {
        private final List<TaskEvent> events = new ArrayList<>();

        @Override
        public void onTasksChanged(TaskEvent event) {
            events.add(event);
        }
    }

    @Test
    void notifiesMultipleObserversOnAddEditToggleAndDelete() {
        TaskModel model = new TaskModel(new TaskStorage());
        RecordingObserver recorder = new RecordingObserver();
        TaskStatsObserver statsObserver = new TaskStatsObserver(false);

        model.addObserver(recorder);
        model.addObserver(statsObserver);
        assertEquals(2, model.getObserverCount());

        Task added = model.addTask(new Task.Builder("Prepare Observer Slides")
                .priority(Priority.HIGH)
                .build());

        assertEquals(1, recorder.events.size());
        assertEquals(TaskEvent.EventType.ADDED, recorder.events.get(0).getType());
        assertTrue(recorder.events.get(0).getMessage().contains("added"));
        assertEquals(1, recorder.events.get(0).getSnapshot().size());
        assertEquals(1, statsObserver.getTotalTasks());
        assertEquals(1, statsObserver.getHighPriorityTasks());
        assertEquals(1, statsObserver.getPendingTasks());
        assertEquals(0, statsObserver.getCompletedTasks());

        Task completed = Task.Builder.from(added)
                .completed(true)
                .priority(Priority.MEDIUM)
                .build();
        assertTrue(model.replaceTask(completed));

        assertEquals(2, recorder.events.size());
        assertEquals(TaskEvent.EventType.UPDATED, recorder.events.get(1).getType());
        assertTrue(recorder.events.get(1).getMessage().contains("updated"));
        assertEquals(1, statsObserver.getCompletedTasks());
        assertEquals(0, statsObserver.getPendingTasks());
        assertEquals(0, statsObserver.getHighPriorityTasks());

        assertTrue(model.deleteTask(added.getId()).isPresent());

        assertEquals(3, recorder.events.size());
        assertEquals(TaskEvent.EventType.DELETED, recorder.events.get(2).getType());
        assertTrue(recorder.events.get(2).getMessage().contains("deleted"));
        assertEquals(0, recorder.events.get(2).getSnapshot().size());
        assertEquals(0, statsObserver.getTotalTasks());
    }

    @Test
    void notifiesObserversAutomaticallyDuringCommandUndoAndRedo() {
        TaskModel model = new TaskModel(new TaskStorage());
        CommandHistory history = new CommandHistory();
        RecordingObserver recorder = new RecordingObserver();
        TaskStatsObserver statsObserver = new TaskStatsObserver(false);

        model.addObserver(recorder);
        model.addObserver(statsObserver);

        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Task 1").priority(Priority.HIGH).build()));
        history.executeCommand(new DeleteTaskCommand(model, 1));
        assertEquals(2, recorder.events.size());
        assertEquals(0, statsObserver.getTotalTasks());

        assertTrue(history.undo().isPresent());
        assertEquals(3, recorder.events.size());
        assertEquals(TaskEvent.EventType.RESTORED, recorder.events.get(2).getType());
        assertTrue(recorder.events.get(2).getMessage().contains("restored"));
        assertEquals(1, statsObserver.getTotalTasks());

        assertTrue(history.redo().isPresent());
        assertEquals(4, recorder.events.size());
        assertEquals(TaskEvent.EventType.DELETED, recorder.events.get(3).getType());
        assertTrue(recorder.events.get(3).getMessage().contains("deleted"));
        assertEquals(0, statsObserver.getTotalTasks());
    }

    @Test
    void auditFileLoggerObserverPersistsEventsToDisk(@TempDir Path tempDir) throws IOException {
        Path auditFile = tempDir.resolve("task_audit.log");
        TaskModel model = new TaskModel(new TaskStorage());
        AuditFileLoggerObserver auditLogger = new AuditFileLoggerObserver(auditFile);
        model.addObserver(auditLogger);

        Task added = model.addTask(new Task.Builder("Audit Me").priority(Priority.HIGH).build());
        model.deleteTask(added.getId());

        assertNull(auditLogger.getLastError());
        assertEquals(2, auditLogger.getRecordedEntries().size());
        assertTrue(Files.exists(auditFile));

        List<String> lines = Files.readAllLines(auditFile);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).contains("[ADDED]"));
        assertTrue(lines.get(0).contains("Audit Me"));
        assertTrue(lines.get(1).contains("[DELETED]"));
    }

    @Test
    void unsubscribedObserverStopsReceivingNotifications() {
        TaskModel model = new TaskModel(new TaskStorage());
        RecordingObserver first = new RecordingObserver();
        RecordingObserver second = new RecordingObserver();

        model.addObserver(first);
        model.addObserver(second);

        model.addTask(new Task.Builder("First").build());
        assertEquals(1, first.events.size());
        assertEquals(1, second.events.size());

        model.removeObserver(first);
        assertEquals(1, model.getObserverCount());

        model.addTask(new Task.Builder("Second").build());
        assertEquals(1, first.events.size());
        assertEquals(2, second.events.size());
    }

    @Test
    void duplicateRegistrationDoesNotNotifySameObserverTwice() {
        TaskModel model = new TaskModel(new TaskStorage());
        RecordingObserver observer = new RecordingObserver();

        model.addObserver(observer);
        model.addObserver(observer);

        assertEquals(1, model.getObserverCount());
        model.addTask(new Task.Builder("Single notification").build());
        assertEquals(1, observer.events.size());
    }

    @Test
    void failedDeleteOrReplaceDoesNotNotifyObservers() {
        TaskModel model = new TaskModel(new TaskStorage());
        RecordingObserver observer = new RecordingObserver();
        model.addObserver(observer);

        assertTrue(model.deleteTask(999).isEmpty());
        Task nonExistent = new Task.Builder("Ghost").id(999).build();
        assertTrue(!model.replaceTask(nonExistent));

        assertEquals(0, observer.events.size());
    }

    @Test
    void throwingObserverDoesNotBlockSubsequentObservers() {
        TaskModel model = new TaskModel(new TaskStorage());
        TaskObserver failingObserver = event -> {
            throw new IllegalStateException("Simulated observer failure");
        };
        RecordingObserver healthyObserver = new RecordingObserver();

        model.addObserver(failingObserver);
        model.addObserver(healthyObserver);

        model.addTask(new Task.Builder("Resilient broadcast").build());

        assertEquals(1, healthyObserver.events.size());
        assertEquals(1, model.getLastNotificationErrors().size());
        assertTrue(model.getLastNotificationErrors().get(0).getMessage().contains("Simulated observer failure"));
    }
}
