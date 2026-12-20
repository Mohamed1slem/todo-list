package com.todolist.controller.command;

import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.TaskModel;
import com.todolist.model.storage.TaskStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests verifying execute, undo, and redo behavior for all Command implementations
 * and {@link CommandHistory}.
 */
class CommandHistoryTest {

    private TaskModel model;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        model = new TaskModel(new TaskStorage());
        history = new CommandHistory();
    }

    @Test
    void addTaskCommandUndoAndRedoPreservesId() {
        Task draft = new Task.Builder("Write unit tests").priority(Priority.HIGH).build();
        history.executeCommand(new AddTaskCommand(model, draft));

        assertEquals(1, model.getAllTasks().size());
        int assignedId = model.getAllTasks().get(0).getId();

        assertTrue(history.undo().isPresent());
        assertTrue(model.getAllTasks().isEmpty());

        assertTrue(history.redo().isPresent());
        assertEquals(1, model.getAllTasks().size());
        assertEquals(assignedId, model.getAllTasks().get(0).getId());
        assertEquals("Write unit tests", model.getAllTasks().get(0).getTitle());
    }

    @Test
    void deleteTaskCommandRestoresTaskAtExactOriginalIndex() {
        history.executeCommand(new AddTaskCommand(model, new Task.Builder("First").build()));
        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Middle").build()));
        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Last").build()));

        int middleId = model.getAllTasks().get(1).getId();
        history.executeCommand(new DeleteTaskCommand(model, middleId));

        assertEquals(2, model.getAllTasks().size());
        assertEquals("Last", model.getAllTasks().get(1).getTitle());

        history.undo();
        assertEquals(3, model.getAllTasks().size());
        assertEquals("Middle", model.getAllTasks().get(1).getTitle());
        assertEquals(middleId, model.getAllTasks().get(1).getId());

        history.redo();
        assertEquals(2, model.getAllTasks().size());
        assertEquals("Last", model.getAllTasks().get(1).getTitle());
    }

    @Test
    void toggleTaskStatusCommandUndoAndRedo() {
        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Toggle me").build()));
        int id = model.getAllTasks().get(0).getId();

        history.executeCommand(new ToggleTaskStatusCommand(model, id));
        assertTrue(model.findTaskById(id).orElseThrow().isCompleted());

        history.undo();
        assertFalse(model.findTaskById(id).orElseThrow().isCompleted());

        history.redo();
        assertTrue(model.findTaskById(id).orElseThrow().isCompleted());
    }

    @Test
    void editTaskCommandUndoAndRedoRestoresExactPreviousState() {
        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Old Title")
                .priority(Priority.LOW)
                .category("Work")
                .build()));
        Task original = model.getAllTasks().get(0);

        Task updated = Task.Builder.from(original)
                .title("New Title")
                .priority(Priority.HIGH)
                .category("Exam")
                .build();
        history.executeCommand(new EditTaskCommand(model, updated));

        Task afterEdit = model.findTaskById(original.getId()).orElseThrow();
        assertEquals("New Title", afterEdit.getTitle());
        assertEquals(Priority.HIGH, afterEdit.getPriority());

        history.undo();
        Task afterUndo = model.findTaskById(original.getId()).orElseThrow();
        assertEquals("Old Title", afterUndo.getTitle());
        assertEquals(Priority.LOW, afterUndo.getPriority());
        assertEquals("Work", afterUndo.getCategory());

        history.redo();
        assertEquals("New Title", model.findTaskById(original.getId()).orElseThrow().getTitle());
    }

    @Test
    void executingNewCommandAfterUndoClearsRedoStack() {
        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Task 1").build()));
        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Task 2").build()));

        history.undo();
        assertTrue(history.canRedo());

        history.executeCommand(new AddTaskCommand(model, new Task.Builder("Task 3").build()));
        assertFalse(history.canRedo());
        assertTrue(history.redo().isEmpty());
    }

    @Test
    void failingCommandDoesNotPolluteUndoHistory() {
        assertThrows(IllegalArgumentException.class,
                () -> history.executeCommand(new DeleteTaskCommand(model, 999)));
        assertFalse(history.canUndo());

        assertThrows(IllegalArgumentException.class,
                () -> history.executeCommand(new ToggleTaskStatusCommand(model, 999)));
        assertFalse(history.canUndo());
    }

    @Test
    void failingUndoLeavesCommandOnUndoStackAndDoesNotPushToRedo() {
        Command failingUndoCommand = new Command() {
            @Override
            public void execute() {
                // succeeds on initial execution
            }

            @Override
            public void undo() {
                throw new IllegalStateException("Simulated undo failure");
            }

            @Override
            public String getDescription() {
                return "Failing Undo Command";
            }
        };

        history.executeCommand(failingUndoCommand);
        assertTrue(history.canUndo());

        assertThrows(IllegalStateException.class, () -> history.undo());
        assertTrue(history.canUndo());
        assertEquals(1, history.getUndoHistory().size());
        assertFalse(history.canRedo());
    }
}
