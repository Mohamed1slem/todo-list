package com.todolist.model.observer;

/**
 * <b>Behavioral Pattern (Observer): Subject Interface.</b>
 *
 * <p>Declares observer subscription and broadcast operations for a task model subject.</p>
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
     * Broadcasts the latest immutable task snapshot and event description to all observers.
     *
     * @param eventMessage summary of the state change
     */
    void notifyObservers(String eventMessage);
}
