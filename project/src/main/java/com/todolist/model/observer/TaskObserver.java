package com.todolist.model.observer;

/**
 * <b>Behavioral Pattern (Observer): Observer Interface.</b>
 *
 * <p>Defines the callback contract for listeners interested in state changes inside a
 * {@link TaskSubject}. Keeping this interface in the Model layer allows multiple independent
 * Swing windows, console views, and persistent audit loggers to subscribe without introducing
 * Model-to-UI or Model-to-Controller dependencies.</p>
 */
public interface TaskObserver {

    /**
     * Called automatically whenever the observed task model changes.
     *
     * @param event immutable event describing what changed and containing the latest task snapshot
     */
    void onTasksChanged(TaskEvent event);
}
