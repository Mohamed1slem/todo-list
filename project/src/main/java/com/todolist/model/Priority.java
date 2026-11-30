package com.todolist.model;

/**
 * Represents the priority level of a {@link Task}.
 * Replaces raw string values to ensure type safety within the Model layer.
 */
public enum Priority {
    LOW,
    MEDIUM,
    HIGH;

    /**
     * Parses a priority string case-insensitively.
     *
     * @param value text representation of priority (e.g., "high", "MEDIUM", "1", "2", "3")
     * @return matching {@link Priority}
     * @throws IllegalArgumentException if value is null, blank, or unrecognized
     */
    public static Priority fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Priority cannot be blank.");
        }
        String normalized = value.trim().toUpperCase();
        return switch (normalized) {
            case "1", "LOW" -> LOW;
            case "2", "MEDIUM" -> MEDIUM;
            case "3", "HIGH" -> HIGH;
            default -> throw new IllegalArgumentException(
                    "Invalid priority '" + value + "'. Allowed values: LOW, MEDIUM, HIGH.");
        };
    }
}
