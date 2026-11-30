package com.todolist.model.observer;

import com.todolist.model.Task;
import java.util.List;

/**
 * <b>Behavioral Pattern (Observer): Observer Interface.</b>
 *
 * <p>Defines the callback contract for listeners interested in state changes inside a
 * {@link TaskSubject}. Keeping this interface in the Model layer allows presentation
 * components to subscribe without introducing Model-to-UI dependencies.</p>
 */
public interface TaskObserver {

    /**
     * Called automatically whenever the observed task list changes.
     *
     * @param tasks        immutable snapshot of all current tasks
     * @param eventMessage concise description of the model change that occurred
     */
    void onTasksChanged(List<Task> tasks, String eventMessage);
}
