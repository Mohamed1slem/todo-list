package com.todolist.model.export;

import com.todolist.model.Task;
import java.io.IOException;
import java.util.List;

/**
 * <b>Structural Pattern (Adapter): Target Interface.</b>
 *
 * <p>Defines the clean, domain-specific export contract expected by {@link com.todolist.model.TaskModel}.
 * External formatting libraries are adapted behind implementations of this interface so the
 * Model never depends on third-party library APIs.</p>
 */
public interface TaskExporter {

    /**
     * Formats the given list of domain tasks into the target output format.
     *
     * @param tasks tasks to export
     * @return formatted text representation
     * @throws IOException if formatting fails
     */
    String export(List<Task> tasks) throws IOException;

    /**
     * @return human-readable name of the export format (e.g., "CSV", "JSON")
     */
    String getFormatName();

    /**
     * @return standard file extension without leading dot (e.g., "csv", "json")
     */
    String getFileExtension();
}
