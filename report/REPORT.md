# Lab 01 Technical Report: GoF Design Patterns and Strict MVC Architecture in a Multi-Window To-Do List System

---

## Title Page

- **Report Title:** Lab 01 — GoF Design Patterns and Strict MVC Architecture: Multi-Window To-Do List Management System (Java 21)
- **Authors:** Khimkhem Mohamed Islem & Mechiakh Mohamed Ouassim (Group 2)
- **Recipient:** Course Instructor — Software Design Methods and Design Patterns (MCLDP)
- **Institution:** Abdelhamid Mehri University, Constantine 2 — Faculty of NTIC, TLSI Department, Master 1 Software Engineering
- **Date:** December 2026 (Academic Year 2026–2027)
- **Source Repository:** https://github.com/Mohamed1slem/todo-list

---

## Table of Contents

1. Executive Summary (Abstract)
2. Introduction
3. Architectural Design: Strict MVC and Dependency Isolation
4. GoF Design Patterns Applied (UML Class Diagrams, Code Structure & Implementation)
   - 4.1 Creational Pattern: Builder (`Task.Builder`)
   - 4.2 Structural Pattern: Adapter (`CsvTaskExportAdapter` & `JsonTaskExportAdapter`)
   - 4.3 Behavioral Pattern: Command (`Command` & `CommandHistory`)
   - 4.4 Behavioral Pattern: Observer (`TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver` & 3 Swing Windows)
   - 4.5 Pattern Selection Summary
5. GitHub Engineering Workflow & DevOps Utilities
6. Verification, Build, and Automated Test Results
7. Conclusion
8. Recommendations and Next Steps
9. References (IEEE)
10. Appendix A: Build, Execution, and Project Structure

---

## 1. Executive Summary (Abstract)

This technical report documents the design, implementation, and verification of a Java 21 **To-Do List Management System** structured under strict **Model-View-Controller (MVC)** separation and four Gang of Four (GoF) design patterns: **Builder**, **Adapter**, **Command**, and **Observer** [1]. The primary engineering objective is to demonstrate how each pattern resolves a concrete architectural problem without violating layer boundaries.

The Model layer (`com.todolist.model`) maintains zero dependencies on user interface or controller packages, enforced programmatically through `MvcArchitectureTest`. In particular, the **Observer** pattern broadcasts immutable `TaskEvent` payloads from `TaskModel` (Concrete Subject) to four decoupled subscribers: three independent Java Swing windows (`TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`) updating on the Event Dispatch Thread [3] and a persistent disk audit logger (`AuditFileLoggerObserver` writing to `task_audit.log`).

Beyond application architecture, the repository adopts four professional **GitHub engineering utilities**—**GitHub Actions CI**, **Issues & Templates**, **Pull Requests & Templates**, and **Semantic Releases (`v1.0.0`)**—to automate quality verification and maintain traceable software delivery. Automated verification confirms that all **22 JUnit 5 tests across 5 test suites pass** with zero failures or skipped cases.

---

## 2. Introduction

### 2.1 Context
Interactive desktop applications frequently suffer from tight coupling between business state, third-party serialization libraries, undo/redo logic, and multiple synchronized views. When user interface windows directly mutate domain structures or manually refresh sibling windows, maintenance cost rises and automated unit testing becomes impractical.

### 2.2 Objectives
The objectives of Lab 01 are to:
1. Enforce strict MVC separation across `model`, `view`, and `controller` packages with verifiable dependency rules.
2. Apply one Creational (**Builder**), one Structural (**Adapter**), and two Behavioral (**Command** and **Observer**) GoF design patterns to justified architectural problems.
3. Document each pattern's static UML 2.5 class structure directly alongside its package layout and Java 21 source code, and verify correctness through an automated JUnit 5 test suite and GitHub CI workflow.

### 2.3 Scope
The system delivers a multi-window Java 21 Swing desktop application (with an optional `--cli` terminal mode) supporting task creation, editing, status toggling, deletion, filtering, multi-step undo/redo, live productivity metrics, real-time event/overdue alerting, persistent disk auditing (`task_audit.log`), JSON storage (`tasks_data.json`), and RFC 4180 CSV / JSON export.

---

## 3. Architectural Design: Strict MVC and Dependency Isolation

Dependencies flow strictly from the View and Controller layers toward the Model layer. Neither the Model nor its sub-packages import classes from `com.todolist.view` or `com.todolist.controller`, and no Model or Controller class writes directly to `System.out` or `System.err`. Table 1 summarizes layer ownership and dependency constraints, and Figure 1 illustrates the package swimlanes.

**Table 1.** MVC Layer Distribution, Owned Classes, and Dependency Rules.

| MVC Layer | Packages & Classes | Responsibilities & Dependency Rules |
| :--- | :--- | :--- |
| **Model** | `com.todolist.model`, `.export`, `.observer`, `.storage`: `Task`, `Task.Builder`, `Priority`, `TaskModel`, `TaskStorage`, `TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver`, `TaskExporter`, `CsvTaskExportAdapter`, `JsonTaskExportAdapter` | Owns domain entities, centralized validation, filtering, JSON persistence, export adapters, typed Observer broadcasting, and persistent disk audit logging (`task_audit.log`). Zero imports from View or Controller. |
| **View** | `com.todolist.view`, `com.todolist.view.swing`: `TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`, `TaskView`, `TaskConsoleView`, `TaskStatsObserver` | Renders three independent Swing GUI windows (plus optional `--cli` console UI). Implements `TaskObserver` to refresh on the Swing Event Dispatch Thread upon `TaskEvent` broadcasts. |
| **Controller** | `com.todolist.controller`, `.command`: `TaskGuiController`, `TaskController`, `Command`, `CommandHistory`, `AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand` | Translates user actions into validated `Task.Builder` instances, executes reversible commands via `CommandHistory`, and selects export adapters. Never manually refreshes sibling windows. |

![Figure 1. High-Level Strict MVC Architecture Swimlanes](UML_MVC_Architecture.png)

*Figure 1. High-Level Strict MVC Architecture Swimlanes (Zero Outgoing Model Dependencies).*

---

## 4. GoF Design Patterns Applied

Each subsection below pairs the pattern's architectural justification with its **UML 2.5 class diagram**, its **code structure**, and the **exact Java 21 source code** implementing it.

---

### 4.1 Creational Pattern: Builder (`Task.Builder`)

**Location:** Model layer (`com.todolist.model.Task.Builder`).

**Problem Solved:** A `Task` entity contains one mandatory field (`title`) and seven optional or defaulted fields (`id`, `description`, `priority`, `dueDate`, `category`, `tags`, `completed`). Validation invariants—rejecting blank titles, titles exceeding 200 characters, invalid ISO-8601 dates, negative identifiers, or blank tags—must execute in one centralized boundary before any instance exists.

**Rejected Alternative:** Telescoping constructors reduce readability and invite positional argument errors; public mutable setters allow partially initialized objects and compromise Undo/Redo snapshot integrity.

**Implementation:** `Task` is immutable (`private final` fields, unmodifiable tag list, private constructor). `Task.Builder` provides a fluent API plus `Builder.from(Task)` for safe edited copies and validates all invariants in `build()`.

![Figure 2. Creational Pattern — Builder Class Diagram](UML_Class_Builder.png)

*Figure 2. Creational Pattern — Builder Class Diagram (`Task.Builder` Validation and Immutability).*

#### Code Structure (Builder Pattern)

```text
com.todolist.model
├── Priority.java          # Enum (LOW, MEDIUM, HIGH) used by Task and Builder
└── Task.java              # Immutable Product (private constructor, final fields)
    └── Task.Builder       # Static nested Builder (fluent API, Builder.from(), build() validation)
```

#### Source Code (`Task.java`)

```java
package com.todolist.model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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

    public int getId()              { return id; }
    public String getTitle()        { return title; }
    public String getDescription()  { return description; }
    public Priority getPriority()   { return priority; }
    public LocalDate getDueDate()   { return dueDate; }
    public String getCategory()     { return category; }
    public List<String> getTags()   { return tags; }
    public boolean isCompleted()    { return completed; }

    public static final class Builder {

        private int id = 0;
        private String title;
        private String description = "";
        private Priority priority = Priority.MEDIUM;
        private LocalDate dueDate = null;
        private String category = "General";
        private final List<String> tags = new ArrayList<>();
        private boolean completed = false;

        public Builder(String title) {
            this.title = title;
        }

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

        public Builder id(int id)                   { this.id = id; return this; }
        public Builder title(String title)          { this.title = title; return this; }
        public Builder description(String desc)     { this.description = desc; return this; }
        public Builder priority(Priority priority)  { this.priority = priority; return this; }
        public Builder dueDate(LocalDate dueDate)   { this.dueDate = dueDate; return this; }
        public Builder category(String category)    { this.category = category; return this; }
        public Builder addTag(String tag)           { this.tags.add(tag); return this; }
        public Builder completed(boolean completed) { this.completed = completed; return this; }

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

        public Builder tags(List<String> tags) {
            if (tags == null) {
                throw new IllegalArgumentException("Tags list cannot be null.");
            }
            this.tags.clear();
            this.tags.addAll(tags);
            return this;
        }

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
```

---

### 4.2 Structural Pattern: Adapter (`CsvTaskExportAdapter` & `JsonTaskExportAdapter`)

**Location:** Model boundary (`com.todolist.model.export`).

**Problem Solved:** Third-party libraries—Apache Commons CSV (`CSVPrinter`, `CSVFormat`) [4] and Google Gson (`Gson`) [5]—expose incompatible APIs that have no awareness of `Task` or Java 21 `LocalDate` formatting.

**Rejected Alternative:** Hand-written CSV string concatenation mixes formatting into `TaskModel` and breaks on embedded commas or double quotes; calling third-party APIs inside the Controller tightly couples control logic to external vendors.

**Implementation:** Both adapters implement the domain `TaskExporter` interface (`export(List<Task>)`, `getFormatName()`, `getFileExtension()`), translating immutable `Task` lists into RFC 4180 CSV or pretty-printed JSON.

![Figure 3. Structural Pattern — Adapter Class Diagram](UML_Class_Adapter.png)

*Figure 3. Structural Pattern — Adapter Class Diagram (`TaskExporter` with Apache Commons CSV and Google Gson).*

#### Code Structure (Adapter Pattern)

```text
com.todolist.model.export
├── TaskExporter.java            # Target Interface expected by TaskModel
├── CsvTaskExportAdapter.java    # Concrete Adapter wrapping Apache Commons CSV (CSVPrinter / CSVFormat)
└── JsonTaskExportAdapter.java   # Concrete Adapter wrapping Google Gson (Gson / GsonBuilder)
```

#### Source Code (`TaskExporter.java`, `CsvTaskExportAdapter.java`, `JsonTaskExportAdapter.java`)

```java
// TaskExporter.java — Target Interface
package com.todolist.model.export;

import com.todolist.model.Task;
import java.io.IOException;
import java.util.List;

public interface TaskExporter {
    String export(List<Task> tasks) throws IOException;
    String getFormatName();
    String getFileExtension();
}
```

```java
// CsvTaskExportAdapter.java — Concrete Adapter for Apache Commons CSV
package com.todolist.model.export;

import com.todolist.model.Task;
import java.io.IOException;
import java.io.StringWriter;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

public class CsvTaskExportAdapter implements TaskExporter {

    private static final String[] HEADERS = {
        "ID", "TITLE", "DESCRIPTION", "PRIORITY", "DUE_DATE", "CATEGORY", "TAGS", "STATUS"
    };

    private final CSVFormat csvFormat;

    public CsvTaskExportAdapter() {
        this.csvFormat = CSVFormat.DEFAULT.builder()
                .setHeader(HEADERS)
                .build();
    }

    @Override
    public String export(List<Task> tasks) throws IOException {
        if (tasks == null) {
            throw new IllegalArgumentException("Tasks list cannot be null.");
        }
        StringWriter out = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(out, csvFormat)) {
            for (Task task : tasks) {
                printer.printRecord(
                        task.getId(),
                        task.getTitle(),
                        task.getDescription(),
                        task.getPriority().name(),
                        task.getDueDate() != null ? task.getDueDate().toString() : "",
                        task.getCategory(),
                        String.join("; ", task.getTags()),
                        task.isCompleted() ? "COMPLETED" : "PENDING"
                );
            }
        }
        return out.toString();
    }

    @Override public String getFormatName()    { return "CSV (Apache Commons CSV)"; }
    @Override public String getFileExtension() { return "csv"; }
}
```

```java
// JsonTaskExportAdapter.java — Concrete Adapter for Google Gson
package com.todolist.model.export;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.todolist.model.Task;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonTaskExportAdapter implements TaskExporter {

    private final Gson gson;

    public JsonTaskExportAdapter() {
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()
                .create();
    }

    @Override
    public String export(List<Task> tasks) {
        if (tasks == null) {
            throw new IllegalArgumentException("Tasks list cannot be null.");
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (Task task : tasks) {
            Map<String, Object> record = new LinkedHashMap<>();
            record.put("id", task.getId());
            record.put("title", task.getTitle());
            record.put("description", task.getDescription());
            record.put("priority", task.getPriority().name());
            record.put("dueDate", task.getDueDate() != null ? task.getDueDate().toString() : null);
            record.put("category", task.getCategory());
            record.put("tags", new ArrayList<>(task.getTags()));
            record.put("status", task.isCompleted() ? "COMPLETED" : "PENDING");
            records.add(record);
        }
        return gson.toJson(records);
    }

    @Override public String getFormatName()    { return "JSON (Google Gson)"; }
    @Override public String getFileExtension() { return "json"; }
}
```

---

### 4.3 Behavioral Pattern: Command (`Command` & `CommandHistory`)

**Location:** Controller layer (`com.todolist.controller.command`), with `TaskModel` acting as Receiver.

**Problem Solved:** Users require reliable multi-step Undo and Redo across additions, edits, status toggles, and deletions, including restoring deleted tasks at their exact prior index.

**Rejected Alternative:** Deep-cloning the entire task list on every edit wastes memory; a monolithic `switch` statement in the Controller scatters reversal logic and violates the Open/Closed Principle [2].

**Implementation:** `Command` declares `execute()`, `undo()`, and `getDescription()`. Four concrete commands (`AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand`) store minimal reversal state, while `CommandHistory` manages `undoStack` and `redoStack`.

![Figure 4. Behavioral Pattern — Command Class Diagram](UML_Class_Command.png)

*Figure 4. Behavioral Pattern — Command Class Diagram (`CommandHistory` Undo/Redo Architecture).*

#### Code Structure (Command Pattern)

```text
com.todolist.controller.command
├── Command.java                  # Command Interface (execute, undo, getDescription)
├── CommandHistory.java           # Invoker managing undoStack & redoStack
├── AddTaskCommand.java           # Concrete Command: adds task / restores exact ID on redo
├── EditTaskCommand.java          # Concrete Command: swaps updated & previous immutable snapshots
├── ToggleTaskStatusCommand.java  # Concrete Command: flips completion status via Task.Builder.from()
└── DeleteTaskCommand.java        # Concrete Command: deletes task & restores exact index on undo
```

#### Source Code (`Command.java`, `CommandHistory.java`, and Concrete Commands)

```java
// Command.java — Command Interface
package com.todolist.controller.command;

public interface Command {
    void execute();
    void undo();
    String getDescription();
}
```

```java
// CommandHistory.java — Invoker & Undo/Redo Stack Manager
package com.todolist.controller.command;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

public class CommandHistory {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void executeCommand(Command command) {
        if (command == null) {
            throw new IllegalArgumentException("Command cannot be null.");
        }
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }

    public Optional<String> undo() {
        if (undoStack.isEmpty()) {
            return Optional.empty();
        }
        Command command = undoStack.pop();
        command.undo();
        redoStack.push(command);
        return Optional.of(command.getDescription());
    }

    public Optional<String> redo() {
        if (redoStack.isEmpty()) {
            return Optional.empty();
        }
        Command command = redoStack.pop();
        command.execute();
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
```

```java
// AddTaskCommand.java — Concrete Command (Add + Exact ID/Index Redo)
package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;

public class AddTaskCommand implements Command {

    private final TaskModel model;
    private final Task draftTask;
    private Task addedTask;
    private int addedIndex = -1;

    public AddTaskCommand(TaskModel model, Task draftTask) {
        if (model == null || draftTask == null) {
            throw new IllegalArgumentException("Model and draft task cannot be null.");
        }
        this.model = model;
        this.draftTask = draftTask;
    }

    @Override
    public void execute() {
        if (addedTask == null) {
            addedTask = model.addTask(draftTask);
            addedIndex = model.indexOfTask(addedTask.getId());
        } else {
            model.restoreTaskAt(addedTask, addedIndex);
        }
    }

    @Override
    public void undo() {
        if (addedTask != null) {
            model.deleteTask(addedTask.getId());
        }
    }

    @Override
    public String getDescription() {
        Task target = (addedTask != null) ? addedTask : draftTask;
        String idPrefix = target.getId() > 0 ? "#" + target.getId() + " " : "";
        return "Add Task " + idPrefix + "\"" + target.getTitle() + "\"";
    }
}
```

```java
// EditTaskCommand.java — Concrete Command (Immutable Snapshot Swap)
package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;

public class EditTaskCommand implements Command {

    private final TaskModel model;
    private final int taskId;
    private final Task updatedTask;
    private Task previousTask;

    public EditTaskCommand(TaskModel model, Task updatedTask) {
        if (model == null || updatedTask == null) {
            throw new IllegalArgumentException("Model and updated task cannot be null.");
        }
        this.model = model;
        this.taskId = updatedTask.getId();
        this.updatedTask = updatedTask;
    }

    @Override
    public void execute() {
        if (previousTask == null) {
            previousTask = model.findTaskById(taskId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Task with ID #" + taskId + " was not found."));
        }
        if (!model.replaceTask(updatedTask)) {
            throw new IllegalStateException("Failed to update task #" + taskId + ".");
        }
    }

    @Override
    public void undo() {
        if (previousTask != null) {
            model.replaceTask(previousTask);
        }
    }

    @Override
    public String getDescription() {
        return "Edit Task #" + taskId + " \"" + updatedTask.getTitle() + "\"";
    }
}
```

```java
// ToggleTaskStatusCommand.java — Concrete Command (Status Flip)
package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;

public class ToggleTaskStatusCommand implements Command {

    private final TaskModel model;
    private final int taskId;
    private Task previousTask;
    private Task toggledTask;

    public ToggleTaskStatusCommand(TaskModel model, int taskId) {
        if (model == null) {
            throw new IllegalArgumentException("Model cannot be null.");
        }
        this.model = model;
        this.taskId = taskId;
    }

    @Override
    public void execute() {
        if (previousTask == null) {
            previousTask = model.findTaskById(taskId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Task with ID #" + taskId + " was not found."));
            toggledTask = Task.Builder.from(previousTask)
                    .completed(!previousTask.isCompleted())
                    .build();
        }
        if (!model.replaceTask(toggledTask)) {
            throw new IllegalStateException("Failed to toggle task #" + taskId + ".");
        }
    }

    @Override
    public void undo() {
        if (previousTask != null) {
            model.replaceTask(previousTask);
        }
    }

    @Override
    public String getDescription() {
        if (toggledTask != null) {
            String targetStatus = toggledTask.isCompleted() ? "COMPLETED" : "PENDING";
            return "Toggle Task #" + taskId + " -> " + targetStatus;
        }
        return "Toggle Task #" + taskId;
    }
}
```

```java
// DeleteTaskCommand.java — Concrete Command (Delete + Exact Index Restore)
package com.todolist.controller.command;

import com.todolist.model.Task;
import com.todolist.model.TaskModel;
import java.util.Optional;

public class DeleteTaskCommand implements Command {

    private final TaskModel model;
    private final int taskId;
    private Task deletedTask;
    private int originalIndex = -1;

    public DeleteTaskCommand(TaskModel model, int taskId) {
        if (model == null) {
            throw new IllegalArgumentException("Model cannot be null.");
        }
        this.model = model;
        this.taskId = taskId;
    }

    @Override
    public void execute() {
        int index = model.indexOfTask(taskId);
        Optional<Task> removed = model.deleteTask(taskId);
        if (removed.isEmpty() || index < 0) {
            throw new IllegalArgumentException("Task with ID #" + taskId + " was not found.");
        }
        this.deletedTask = removed.get();
        this.originalIndex = index;
    }

    @Override
    public void undo() {
        if (deletedTask != null) {
            model.restoreTaskAt(deletedTask, originalIndex);
        }
    }

    @Override
    public String getDescription() {
        if (deletedTask != null) {
            return "Delete Task #" + taskId + " \"" + deletedTask.getTitle() + "\"";
        }
        return "Delete Task #" + taskId;
    }
}
```

---

### 4.4 Behavioral Pattern: Observer (`TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver` & 3 Swing Windows)

**Location:** Contracts and persistent logger in `com.todolist.model.observer`; Concrete Subject in `TaskModel`; three GUI Concrete Observers in `com.todolist.view.swing`.

**Problem Solved:** Whenever any mutation or Undo/Redo alters `TaskModel`, four independent subsystems must react immediately: (1) `TaskManagerFrame` refreshes the main task table and Undo/Redo button states; (2) `LiveStatsDashboardFrame` recalculates Total, Completed, Pending, High-Priority, Overdue KPIs, completion percentage, and category counts; (3) `ActivityAlertsFrame` streams the live event feed and updates overdue/high-priority alert banners; and (4) `AuditFileLoggerObserver` appends a timestamped line to `task_audit.log` on disk. Under strict MVC, `TaskModel` must not import any Swing window or controller.

**Rejected Alternatives:**
- *Manual cross-window refresh calls in the Controller:* Introduces severe tight coupling between independent windows and mixes disk auditing into UI control logic.
- *Periodic timer polling from each Swing window:* Wastes CPU cycles, introduces visible latency, and fails to capture transient events (such as Undo/Redo) reliably for persistent auditing.

**Implementation:** `TaskModel` implements `TaskSubject` and broadcasts immutable `TaskEvent` payloads (`ADDED`, `UPDATED`, `DELETED`, `RESTORED`) via `notifyObservers(TaskEvent)`. All three Swing windows safely dispatch UI updates via `SwingUtilities.invokeLater(...)` [3], while `AuditFileLoggerObserver` writes directly to `task_audit.log`.

![Figure 5. Behavioral Pattern — UML 2.5 Observer Class Diagram](UML_Class_Observer.png)

*Figure 5. Behavioral Pattern — UML 2.5 Observer Class Diagram (`TaskModel` Subject, `TaskEvent` Payload, `AuditFileLoggerObserver`, and 3 Swing Windows).*

#### Code Structure (Observer Pattern)

```text
com.todolist.model
├── TaskModel.java                     # Concrete Subject (implements TaskSubject, broadcasts TaskEvent)
└── observer/
    ├── TaskSubject.java               # Subject Interface (addObserver, removeObserver, notifyObservers)
    ├── TaskObserver.java              # Observer Interface (onTasksChanged(TaskEvent))
    ├── TaskEvent.java                 # Immutable Event Payload (EventType, timestamp, task, snapshot)
    └── AuditFileLoggerObserver.java   # Concrete Observer #4 (appends timestamped lines to task_audit.log)

com.todolist.view.swing
├── TaskManagerFrame.java              # Concrete Observer #1 (main task table + Undo/Redo controls)
├── LiveStatsDashboardFrame.java       # Concrete Observer #2 (live KPIs, progress bar, category breakdown)
└── ActivityAlertsFrame.java           # Concrete Observer #3 (real-time event stream + overdue alerts)
```

#### Source Code (`TaskSubject`, `TaskObserver`, `TaskEvent`, `TaskModel` Broadcast, `AuditFileLoggerObserver`, and Swing Observer Callback)

```java
// TaskSubject.java — Subject Interface
package com.todolist.model.observer;

public interface TaskSubject {
    void addObserver(TaskObserver observer);
    void removeObserver(TaskObserver observer);
    void notifyObservers(TaskEvent event);
}
```

```java
// TaskObserver.java — Observer Interface
package com.todolist.model.observer;

public interface TaskObserver {
    void onTasksChanged(TaskEvent event);
}
```

```java
// TaskEvent.java — Immutable Event Payload
package com.todolist.model.observer;

import com.todolist.model.Task;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

public final class TaskEvent {

    public enum EventType { ADDED, UPDATED, DELETED, RESTORED }

    private static final DateTimeFormatter LOG_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final EventType type;
    private final Instant timestamp;
    private final Task affectedTask;
    private final List<Task> snapshot;
    private final String message;

    public TaskEvent(EventType type, Task affectedTask, List<Task> snapshot, String message) {
        if (type == null)     throw new IllegalArgumentException("EventType cannot be null.");
        if (snapshot == null) throw new IllegalArgumentException("Task snapshot cannot be null.");
        this.type = type;
        this.timestamp = Instant.now();
        this.affectedTask = affectedTask;
        this.snapshot = Collections.unmodifiableList(snapshot);
        this.message = (message == null) ? "" : message;
    }

    public EventType getType()      { return type; }
    public Instant getTimestamp()   { return timestamp; }
    public Task getAffectedTask()   { return affectedTask; }
    public List<Task> getSnapshot() { return snapshot; }
    public String getMessage()      { return message; }

    public String formatLogLine() {
        return String.format("[%s] [%s] %s (Total tasks: %d)",
                LOG_TIME_FORMAT.format(timestamp), type.name(), message, snapshot.size());
    }
}
```

```java
// TaskModel.java (Observer Excerpt) — Concrete Subject
public class TaskModel implements TaskSubject {

    private final List<TaskObserver> observers = new ArrayList<>();

    @Override
    public void addObserver(TaskObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException("TaskObserver cannot be null.");
        }
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void removeObserver(TaskObserver observer) {
        if (observer != null) {
            observers.remove(observer);
        }
    }

    @Override
    public void notifyObservers(TaskEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("TaskEvent cannot be null.");
        }
        for (TaskObserver observer : new ArrayList<>(observers)) {
            observer.onTasksChanged(event);
        }
    }
}
```

```java
// AuditFileLoggerObserver.java — Concrete Observer #4 (Disk Audit Logger)
package com.todolist.model.observer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AuditFileLoggerObserver implements TaskObserver {

    private final Path logFilePath;
    private final List<String> recordedEntries = new ArrayList<>();
    private String lastError;

    public AuditFileLoggerObserver(Path logFilePath) {
        if (logFilePath == null) {
            throw new IllegalArgumentException("Audit log file path cannot be null.");
        }
        this.logFilePath = logFilePath;
    }

    @Override
    public void onTasksChanged(TaskEvent event) {
        if (event == null) {
            return;
        }
        String line = event.formatLogLine();
        recordedEntries.add(line);
        try {
            Path parent = logFilePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(logFilePath, line + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            this.lastError = null;
        } catch (IOException e) {
            this.lastError = "Failed to write audit log: " + e.getMessage();
        }
    }

    public List<String> getRecordedEntries() { return Collections.unmodifiableList(recordedEntries); }
    public String getLastError()             { return lastError; }
}
```

```java
// LiveStatsDashboardFrame.java (Observer Excerpt) — Concrete Swing Observer (EDT-Safe)
public class LiveStatsDashboardFrame extends JFrame implements TaskObserver {

    @Override
    public void onTasksChanged(TaskEvent event) {
        Runnable updateUi = () -> updateMetrics(event.getSnapshot());
        if (SwingUtilities.isEventDispatchThread()) {
            updateUi.run();
        } else {
            SwingUtilities.invokeLater(updateUi);
        }
    }
}
```

---

### 4.5 Pattern Selection Summary

Table 2 consolidates all four patterns, their rejected alternatives, and their MVC layer placement.

**Table 2.** Summary of GoF Design Patterns, Rejected Alternatives, and MVC Placement.

| Category | Pattern & Classes | Rejected Alternative | MVC Placement |
| :--- | :--- | :--- | :--- |
| Creational | Builder (`Task.Builder`) | Telescoping constructor / mutable setters | Model (`com.todolist.model`) |
| Structural | Adapter (`CsvTaskExportAdapter`, `JsonTaskExportAdapter`) | Manual CSV concatenation / direct vendor calls | Model boundary (`model.export`) |
| Behavioral #1 | Command (`Command`, `CommandHistory`, 4 commands) | Full-list cloning / Controller `switch` undo | Controller (Receiver: `TaskModel`) |
| Behavioral #2 | Observer (`TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver`, 3 Swing windows) | Manual cross-window refresh / timer polling | Model contract & Audit -> Swing View observers |

---

## 5. GitHub Engineering Workflow & DevOps Utilities

To complement clean object-oriented design with modern software engineering practices, the public repository (`https://github.com/Mohamed1slem/todo-list`) integrates **four core GitHub utilities** that automate quality gates, standardize collaboration, and version formal deliverables. Table 3 summarizes each utility and its concrete artifact in the repository.

**Table 3.** Four GitHub Engineering Utilities Configured in `Mohamed1slem/todo-list`.

| # | GitHub Utility | Repository Artifact / Evidence | Engineering Purpose |
| :-: | :--- | :--- | :--- |
| **1** | **GitHub Actions CI** | `.github/workflows/ci.yml` (`Java 21 CI (Maven & JUnit 5)`) + live README status badge | Automatically checks out the code on `ubuntu-latest`, provisions Temurin JDK 21 with Maven caching, and runs `mvn -B test` (all 22 JUnit 5 + `MvcArchitectureTest` checks) on every push and Pull Request targeting `main`. |
| **2** | **GitHub Issues & Templates** | `.github/ISSUE_TEMPLATE/bug_report.md`, `.github/ISSUE_TEMPLATE/feature_request.md`, closed Issues `#1` & `#2` | Standardizes defect reporting and enhancement proposals by requiring affected MVC layers, reproduction steps, and `MvcArchitectureTest` acceptance criteria. |
| **3** | **Pull Requests & PR Template** | `.github/PULL_REQUEST_TEMPLATE.md`, merged PR `#3` (`feature/github-ci-and-docs` -> `main`) | Enforces a feature-branch review workflow with a mandatory verification checklist (JDK 21 build, JUnit 5 pass, strict MVC isolation, documentation sync) and automatic issue closure (`Closes #1`, `Closes #2`). |
| **4** | **GitHub Releases (SemVer)** | Release `v1.0.0 — Lab 01 Final Submission (MVC + 4 GoF Patterns)` | Publishes an immutable, semantically versioned milestone snapshot of the verified Lab 01 codebase and technical report for grading and archival. |

---

## 6. Verification, Build, and Automated Test Results

The project compiles under JDK 21 (`compile.bat` / Maven) and is verified locally via `test.bat` as well as remotely in GitHub Actions CI (`mvn -B test`) across 22 automated JUnit 5 tests [6]. Table 4 reports the test suite breakdown.

**Table 4.** Automated JUnit 5 Test Suite Results (`test.bat` & GitHub Actions CI, JDK 21).

| Test Suite | Passed / Total | Verified Behavior |
| :--- | :---: | :--- |
| `TaskBuilderTest` | 5 / 5 | Default values, optional fields, validation rejections, tag immutability, `Builder.from()` |
| `CommandHistoryTest` | 6 / 6 | Add/Edit/Toggle/Delete execute, undo, redo, index/ID restoration, redo stack clearing |
| `TaskExporterAdapterTest` | 3 / 3 | Commons CSV RFC 4180 escaping, Gson JSON formatting, adapter swapping, UTF-8 file export |
| `TaskObserverTest` | 6 / 6 | Typed `TaskEvent` broadcasts, automatic Undo/Redo notifications, persistent `AuditFileLoggerObserver` disk writes, unsubscribe, duplicate guard, failed mutation safety |
| `MvcArchitectureTest` | 2 / 2 | Zero View/Controller imports or console prints in Model; Controller depends on abstractions only |
| **Total** | **22 / 22** | **0 failed, 0 skipped** |

Sample persistent audit log output written automatically by `AuditFileLoggerObserver` to `task_audit.log`:

```text
[2026-12-06 19:25:43] [ADDED] Task #1 added: "Audit Me" (Total tasks: 1)
[2026-12-06 19:25:43] [DELETED] Task #1 deleted: "Audit Me" (Total tasks: 0)
```

---

## 7. Conclusion

The To-Do List Management System satisfies every objective of Lab 01. Strict MVC dependency isolation is enforced and automatically verified by `MvcArchitectureTest`, and all four GoF patterns—Builder, Adapter, Command, and Observer—address genuine architectural requirements with full traceability between their UML class diagrams, package structures, and Java 21 implementations. Pairing this architecture with four GitHub engineering utilities (Actions CI, Issue templates, PR workflow, and Semantic Releases) ensures reproducible builds and 22/22 passing automated tests.

---

## 8. Recommendations and Next Steps

1. **Database Persistence Adapter:** Introduce a `TaskStorage` interface with a SQLite implementation alongside the existing JSON file storage to support larger task volumes.
2. **Scheduled Deadline Reminders:** Add a background `ScheduledExecutorService` monitor that emits overdue reminder events into the existing `TaskObserver` pipeline.
3. **Automated GUI Testing:** Integrate AssertJ Swing or headless EDT verification tests to validate table rendering and dialog workflows automatically in CI.

---

## 9. References (IEEE)

[1] E. Gamma, R. Helm, R. Johnson, and J. Vlissides, *Design Patterns: Elements of Reusable Object-Oriented Software*. Reading, MA, USA: Addison-Wesley, 1994.

[2] E. Freeman and E. Robson, *Head First Design Patterns: Building Extensible and Maintainable Object-Oriented Software*, 2nd ed. Sebastopol, CA, USA: O'Reilly Media, 2020.

[3] Oracle Corporation, "Concurrency in Swing — The Event Dispatch Thread," *The Java Tutorials*, 2024. [Online]. Available: https://docs.oracle.com/javase/tutorial/uiswing/concurrency/dispatch.html

[4] Apache Software Foundation, "Apache Commons CSV 1.10.0 Documentation," 2023. [Online]. Available: https://commons.apache.org/proper/commons-csv/

[5] Google LLC, "Gson 2.11.0 User Guide," 2024. [Online]. Available: https://github.com/google/gson

[6] JUnit Team, "JUnit 5 User Guide (Version 5.11.0)," 2024. [Online]. Available: https://junit.org/junit5/docs/current/user-guide/

---

## 10. Appendix A: Build, Execution, and Project Structure

- **Compile:** `project\compile.bat` (JDK 21 `javac`, UTF-8, outputs to `target\classes` and `target\test-classes`)
- **Run Automated Tests:** `project\test.bat` or `mvn -B test` (executes all 22 JUnit 5 tests)
- **Launch Multi-Window Swing GUI:** `project\run.bat` (opens `TaskManagerFrame`, `LiveStatsDashboardFrame`, and `ActivityAlertsFrame` side-by-side and logs events to `task_audit.log`)
- **Launch Optional Console Mode:** `java -cp "target\classes;lib\commons-csv-1.10.0.jar;lib\gson-2.11.0.jar" com.todolist.Main --cli`
