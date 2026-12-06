package com.todolist.model.observer;

/**
 * <b>Behavioral Pattern (Observer): Subject Interface.</b>
 *
 * <p>Declares observer subscription and event broadcast operations for a task model subject.</p>
 */
public interface TaskSubject {

    /**
     * Registers an observer to receive future change notifications.
     *
     * @param observer listener to attach (must not be null)
     */
    void addObserver(TaskObserver observer);

    /**
     * Unregisters a previously attached observer.
     *
     * @param observer listener to detach
     */
    void removeObserver(TaskObserver observer);

    /**
     * Broadcasts a typed {@link TaskEvent} carrying the latest immutable task snapshot
     * and change metadata to all attached observers.
     *
     * @param event immutable event describing the state change
     */
    void notifyObservers(TaskEvent event);
}
