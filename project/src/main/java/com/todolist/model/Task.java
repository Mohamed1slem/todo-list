package com.todolist.model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable domain entity representing a To-Do task.
 *
 * <p><b>Creational Pattern (Builder):</b> Instances are created exclusively via
 * {@link Task.Builder}, which accepts the required title, offers fluent optional
 * setters, and performs centralized validation inside {@link Builder#build()}.</p>
 */
public final class Task {

    private final int id;
    private final String title;
    private final String description;
    private final Priority priority;
    private final LocalDate dueDate;
    private final String category;
    private final List<String> tags;
    private final boolean completed;

    private Task(Builder builder) {
        this.id = builder.id;
        this.title = builder.title;
        this.description = builder.description;
        this.priority = builder.priority;
        this.dueDate = builder.dueDate;
        this.category = builder.category;
        this.tags = Collections.unmodifiableList(new ArrayList<>(builder.tags));
        this.completed = builder.completed;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Priority getPriority() {
        return priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getCategory() {
        return category;
    }

    public List<String> getTags() {
        return tags;
    }

    public boolean isCompleted() {
        return completed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Task other)) {
            return false;
        }
        return id == other.id
                && completed == other.completed
                && Objects.equals(title, other.title)
                && Objects.equals(description, other.description)
                && priority == other.priority
                && Objects.equals(dueDate, other.dueDate)
                && Objects.equals(category, other.category)
                && Objects.equals(tags, other.tags);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, priority, dueDate, category, tags, completed);
    }

    @Override
    public String toString() {
        String status = completed ? "[X] COMPLETED" : "[ ] PENDING";
        String due = (dueDate != null) ? dueDate.toString() : "None";
        String tagText = tags.isEmpty() ? "None" : String.join(", ", tags);
        return String.format("#%d %s | %s | Priority: %s | Due: %s | Category: %s | Tags: [%s]",
                id, status, title, priority, due, category, tagText);
    }

    /**
     * Creational Builder for constructing validated, immutable {@link Task} objects.
     */
    public static final class Builder {

        private int id = 0;
        private String title;
        private String description = "";
        private Priority priority = Priority.MEDIUM;
        private LocalDate dueDate = null;
        private String category = "General";
        private final List<String> tags = new ArrayList<>();
        private boolean completed = false;

        /**
         * Creates a builder with the single required field.
         *
         * @param title task title (validated in {@link #build()})
         */
        public Builder(String title) {
            this.title = title;
        }

        /**
         * Creates a builder pre-populated with all fields of an existing task.
         * Useful for creating modified immutable copies during edit or status toggle.
         *
         * @param existing source task to copy
         * @return pre-populated builder
         */
        public static Builder from(Task existing) {
            if (existing == null) {
                throw new IllegalArgumentException("Existing task cannot be null.");
            }
            return new Builder(existing.getTitle())
                    .id(existing.getId())
                    .description(existing.getDescription())
                    .priority(existing.getPriority())
                    .dueDate(existing.getDueDate())
                    .category(existing.getCategory())
                    .tags(existing.getTags())
                    .completed(existing.isCompleted());
        }

        public Builder id(int id) {
            this.id = id;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder priority(Priority priority) {
            this.priority = priority;
            return this;
        }

        public Builder dueDate(LocalDate dueDate) {
            this.dueDate = dueDate;
            return this;
        }

        /**
         * Sets the due date from an ISO-8601 string ({@code YYYY-MM-DD}).
         * Blank or null clears the due date.
         *
         * @param isoDate date string in {@code YYYY-MM-DD} format, or null/blank
         * @return this builder
         * @throws IllegalArgumentException if non-blank text is not a valid ISO date
         */
        public Builder dueDate(String isoDate) {
            if (isoDate == null || isoDate.trim().isEmpty()) {
                this.dueDate = null;
                return this;
            }
            try {
                this.dueDate = LocalDate.parse(isoDate.trim());
                return this;
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(
                        "Invalid due date '" + isoDate + "'. Expected format: YYYY-MM-DD.", e);
            }
        }

        public Builder category(String category) {
            this.category = category;
            return this;
        }

        public Builder tags(List<String> tags) {
            if (tags == null) {
                throw new IllegalArgumentException("Tags list cannot be null.");
            }
            this.tags.clear();
            this.tags.addAll(tags);
            return this;
        }

        public Builder addTag(String tag) {
            this.tags.add(tag);
            return this;
        }

        public Builder completed(boolean completed) {
            this.completed = completed;
            return this;
        }

        /**
         * Validates all fields in one place and constructs an immutable {@link Task}.
         *
         * @return validated immutable {@link Task}
         * @throws IllegalArgumentException if any invariant is violated
         */
        public Task build() {
            if (title == null || title.trim().isEmpty()) {
                throw new IllegalArgumentException("Task title cannot be null or blank.");
            }
            String trimmedTitle = title.trim();
            if (trimmedTitle.length() > 200) {
                throw new IllegalArgumentException("Task title cannot exceed 200 characters.");
            }
            if (id < 0) {
                throw new IllegalArgumentException("Task ID cannot be negative.");
            }
            if (priority == null) {
                throw new IllegalArgumentException("Task priority cannot be null.");
            }

            Set<String> normalizedTags = new LinkedHashSet<>();
            for (String rawTag : tags) {
                if (rawTag == null || rawTag.trim().isEmpty()) {
                    throw new IllegalArgumentException("Task tags cannot contain null or blank values.");
                }
                normalizedTags.add(rawTag.trim());
            }

            this.title = trimmedTitle;
            this.description = (description == null) ? "" : description.trim();
            this.category = (category == null || category.trim().isEmpty()) ? "General" : category.trim();
            this.tags.clear();
            this.tags.addAll(normalizedTags);

            return new Task(this);
        }
    }
}
