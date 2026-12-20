package com.todolist.controller.command;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * <b>Behavioral Pattern (Command): Invoker &amp; Undo/Redo History.</b>
 *
 * <p>Executes commands and tracks them across two stacks ({@code undoStack} and
 * {@code redoStack}). Executing any new command clears {@code redoStack} to preserve
 * chronological consistency.</p>
 */
public class CommandHistory {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    /**
     * Executes a command and, only if execution succeeds without throwing an exception,
     * pushes it onto {@code undoStack} and clears {@code redoStack}.
     *
     * @param command command to execute
     */
    public void executeCommand(Command command) {
        if (command == null) {
            throw new IllegalArgumentException("Command cannot be null.");
        }
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public Optional<String> undo() {
        if (undoStack.isEmpty()) {
            return Optional.empty();
        }
        Command command = undoStack.peek();
        command.undo();
        undoStack.pop();
        redoStack.push(command);
        return Optional.of(command.getDescription());
    }

    public Optional<String> redo() {
        if (redoStack.isEmpty()) {
            return Optional.empty();
        }
        Command command = redoStack.peek();
        command.execute();
        redoStack.pop();
        undoStack.push(command);
        return Optional.of(command.getDescription());
    }

    public List<String> getUndoHistory() {
        List<String> entries = new ArrayList<>();
        for (Command command : undoStack) {
            entries.add(command.getDescription());
        }
        return Collections.unmodifiableList(entries);
    }

    public List<String> getRedoHistory() {
        List<String> entries = new ArrayList<>();
        for (Command command : redoStack) {
            entries.add(command.getDescription());
        }
        return Collections.unmodifiableList(entries);
    }
}
