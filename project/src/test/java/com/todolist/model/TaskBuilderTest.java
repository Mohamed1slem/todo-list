package com.todolist.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link Task} and {@link Task.Builder} validation and immutability.
 */
class TaskBuilderTest {

    @Test
    void buildsWithRequiredTitleOnlyAndAppliesDefaults() {
        Task task = new Task.Builder("  Study Design Patterns  ").build();

        assertEquals(0, task.getId());
        assertEquals("Study Design Patterns", task.getTitle());
        assertEquals("", task.getDescription());
        assertEquals(Priority.MEDIUM, task.getPriority());
        assertNull(task.getDueDate());
        assertEquals("General", task.getCategory());
        assertTrue(task.getTags().isEmpty());
        assertFalse(task.isCompleted());
    }

    @Test
    void buildsWithAllOptionalFields() {
        Task task = new Task.Builder("Submit Lab Report")
                .id(5)
                .description("Upload PDF and code archive")
                .priority(Priority.HIGH)
                .dueDate("2026-12-15")
                .category("University")
                .addTag("mcldp")
                .addTag("uml")
                .addTag("mcldp") // duplicate trimmed tag deduplicated
                .completed(true)
                .build();

        assertEquals(5, task.getId());
        assertEquals("Submit Lab Report", task.getTitle());
        assertEquals("Upload PDF and code archive", task.getDescription());
        assertEquals(Priority.HIGH, task.getPriority());
        assertEquals(LocalDate.of(2026, 12, 15), task.getDueDate());
        assertEquals("University", task.getCategory());
        assertEquals(List.of("mcldp", "uml"), task.getTags());
        assertTrue(task.isCompleted());
    }

    @Test
    void enforcesTagListImmutability() {
        List<String> mutable = new ArrayList<>();
        mutable.add("alpha");
        Task task = new Task.Builder("Immutable Check").tags(mutable).build();

        mutable.add("beta");
        assertEquals(List.of("alpha"), task.getTags());
        assertThrows(UnsupportedOperationException.class, () -> task.getTags().add("gamma"));
    }

    @Test
    void rejectsInvalidInputsInBuild() {
        assertThrows(IllegalArgumentException.class, () -> new Task.Builder(null).build());
        assertThrows(IllegalArgumentException.class, () -> new Task.Builder("   ").build());
        assertThrows(IllegalArgumentException.class, () -> new Task.Builder("Valid").id(-1).build());
        assertThrows(IllegalArgumentException.class, () -> new Task.Builder("Valid").priority(null).build());
        assertThrows(IllegalArgumentException.class, () -> new Task.Builder("Valid").dueDate("2026-13-45"));
        assertThrows(IllegalArgumentException.class, () -> new Task.Builder("Valid").addTag("   ").build());
        assertThrows(IllegalArgumentException.class, () -> new Task.Builder("Valid").tags(null));
    }

    @Test
    void copyBuilderFromExistingTaskPreservesOtherFields() {
        Task original = new Task.Builder("Draft UML")
                .id(3)
                .description("Class and sequence diagrams")
                .priority(Priority.HIGH)
                .dueDate(LocalDate.of(2026, 12, 1))
                .category("Study")
                .tags(List.of("uml"))
                .completed(false)
                .build();

        Task modified = Task.Builder.from(original)
                .completed(true)
                .priority(Priority.LOW)
                .build();

        assertEquals(3, modified.getId());
        assertEquals("Draft UML", modified.getTitle());
        assertEquals("Class and sequence diagrams", modified.getDescription());
        assertEquals(Priority.LOW, modified.getPriority());
        assertEquals(LocalDate.of(2026, 12, 1), modified.getDueDate());
        assertEquals("Study", modified.getCategory());
        assertEquals(List.of("uml"), modified.getTags());
        assertTrue(modified.isCompleted());
        assertFalse(original.isCompleted());
    }
}
