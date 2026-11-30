package com.todolist.controller.command;

/**
 * <b>Behavioral Pattern (Command): Command Interface.</b>
 *
 * <p>Encapsulates a reversible user action targeting {@link com.todolist.model.TaskModel}.
 * Each concrete command knows both how to execute the action and how to undo it cleanly.</p>
 */
public interface Command {

    /**
     * Performs (or re-performs) the encapsulated task operation.
     */
    void execute();

    /**
     * Reverses the exact effect of {@link #execute()}.
     */
    void undo();

    /**
     * @return concise human-readable description shown in command history
     */
    String getDescription();
}
