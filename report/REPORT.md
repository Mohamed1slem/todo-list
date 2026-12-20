# Lab 01 Technical Report: GoF Design Patterns and Strict MVC Architecture in a Multi-Window To-Do List System

---

## Title Page

- **Report Title:** Lab 01 — GoF Design Patterns and Strict MVC Architecture: Multi-Window To-Do List Management System (Java 21)
- **Authors:** Khimkhem Mohamed Islem & Mechiakh Mohamed Ouassim (Group 2)
- **Recipient:** Dr. Kamel BOUKHELFA — Course Instructor, Software Design Methods and Design Patterns (MCLDP)
- **Institution:** Abdelhamid Mehri University, Constantine 2 — Faculty of NTIC, TLSI Department, Master 1 Software Engineering
- **Date:** December 2026 (Academic Year 2026–2027)
- **Source Repository:** https://github.com/Mohamed1slem/todo-list

---

## Table of Contents

1. Executive Summary (Abstract)
2. Introduction
3. Architectural Design: Strict MVC, Dependency Isolation & SOLID Principles
   - 3.1 Layer Responsibilities and Dependency Rules
   - 3.2 Related Design Principles (SOLID)
4. GoF Design Patterns Applied (UML Class Diagrams, Excerpts & Design Analysis)
   - 4.1 Creational Pattern: Builder (Task.Builder)
   - 4.2 Structural Pattern: Adapter (CsvTaskExportAdapter & JsonTaskExportAdapter)
   - 4.3 Behavioral Pattern: Command (Command & CommandHistory)
   - 4.4 Behavioral Pattern: Observer (TaskSubject, TaskObserver, TaskEvent, AuditFileLoggerObserver & 3 Swing Windows)
   - 4.5 Pattern Selection Summary
5. Dynamic Behavioral Modeling (UML 2.5 Sequence Diagrams)
   - 5.1 Observer Broadcast on Task Edit
   - 5.2 Command Undo Flow with Event Broadcast
6. Design Trade-offs & Limitations
7. GitHub Engineering Workflow & DevOps Utilities
8. Verification, Build, and Automated Test Results
9. Runtime Evidence
10. Conclusion
11. Recommendations and Next Steps
12. References (IEEE)
13. Appendix A: Build, Execution, and Project Structure
14. Appendix B: Full Source Code Reference (GitHub Links)

---

## 1. Executive Summary (Abstract)

This technical report documents the design, implementation, and verification of a Java 21 **To-Do List Management System** structured under strict **Model-View-Controller (MVC)** separation and four Gang of Four (GoF) design patterns: **Builder**, **Adapter**, **Command**, and **Observer** [1]. The primary engineering objective is to demonstrate how each pattern resolves a concrete architectural problem while preserving verifiable layer boundaries.

The Model layer (`com.todolist.model`) maintains zero dependencies on user interface or controller packages, verified automatically by `MvcArchitectureTest`. In particular, the **Observer** pattern broadcasts immutable `TaskEvent` payloads from `TaskModel` (Concrete Subject) to four decoupled subscribers: three independent Java Swing windows (`TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`) updating on the Event Dispatch Thread (EDT) [3] and a persistent disk audit logger (`AuditFileLoggerObserver` writing to `task_audit.log`).

Beyond application architecture, the public repository adopts four **GitHub engineering utilities**—**GitHub Actions CI**, **Issues & Templates**, **Pull Requests & Templates**, and **Semantic Versioning (SemVer) Releases (`v1.0.0`)**—to automate quality verification and maintain traceable software delivery. Following a post-release design review of `v1.0.0`, two hardening fixes (per-observer exception isolation and peek-before-pop undo/redo safety) were committed to `main` (designated `v1.1.0` post-review hardening); all **24 JUnit 5 tests across 5 test suites pass** with zero failures or skipped cases.

---

## 2. Introduction

### 2.1 Context
Interactive desktop applications frequently suffer from tight coupling between business state, third-party serialization libraries, undo/redo logic, and multiple synchronized views. When user interface windows directly mutate domain structures or manually refresh sibling windows, maintenance cost rises and automated unit testing becomes impractical.

### 2.2 Objectives
The objectives of Lab 01 are to:
1. Enforce strict MVC separation across `model`, `view`, and `controller` packages with automated architectural verification.
2. Apply one Creational (**Builder**), one Structural (**Adapter**), and two Behavioral (**Command** and **Observer**) GoF design patterns to justified architectural problems.
3. Document static and dynamic structures using UML 2.5 class and sequence diagrams, critically evaluate implementation trade-offs, and verify correctness through an automated JUnit 5 test suite and GitHub Actions CI pipeline.

### 2.3 Scope
The system delivers a multi-window Java 21 Swing desktop application (with an optional `--cli` terminal mode) supporting task creation, editing, status toggling, deletion, filtering, multi-step undo/redo, live productivity metrics, real-time event/overdue alerting, persistent disk auditing (`task_audit.log`), JSON storage (`tasks_data.json`), and RFC 4180 CSV / JSON export.

---

## 3. Architectural Design: Strict MVC, Dependency Isolation & SOLID Principles

### 3.1 Layer Responsibilities and Dependency Rules

Dependencies flow strictly from the View and Controller layers toward the Model layer. Neither the Model nor its sub-packages import classes from `com.todolist.view` or `com.todolist.controller`, and no Model or Controller class writes directly to `System.out` or `System.err`. Table 1 summarizes layer ownership and dependency constraints, and Figure 1 illustrates the package swimlanes.

**Table 1.** MVC Layer Distribution, Owned Classes, and Dependency Rules.

| MVC Layer | Packages & Classes | Responsibilities & Dependency Rules |
| :--- | :--- | :--- |
| **Model** | `com.todolist.model`, `.export`, `.observer`, `.storage`: `Task`, `Task.Builder`, `Priority`, `TaskModel`, `TaskStorage`, `TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver`, `TaskExporter`, `CsvTaskExportAdapter`, `JsonTaskExportAdapter` | Owns domain entities, centralized validation, filtering, JSON persistence, export adapters, typed Observer broadcasting, and persistent disk audit logging (`task_audit.log`). Zero imports from View or Controller; zero console printing. |
| **View** | `com.todolist.view`, `com.todolist.view.swing`: `TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`, `TaskView`, `TaskConsoleView`, `TaskStatsObserver` | Renders three independent Swing GUI windows (plus optional `--cli` console UI). Implements `TaskObserver` to refresh on the Swing Event Dispatch Thread upon `TaskEvent` broadcasts. |
| **Controller** | `com.todolist.controller`, `.command`: `TaskGuiController`, `TaskController`, `Command`, `CommandHistory`, `AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand` | Translates user actions into validated `Task.Builder` instances, executes reversible commands via `CommandHistory`, and selects export adapters. Depends on `TaskView` (never `TaskConsoleView`) for CLI mode, holds no Swing window references, and delegates mutations to `TaskModel`. |

![Figure 1. High-Level Strict MVC Architecture Swimlanes](UML_MVC_Architecture.png)

*Figure 1. High-Level Strict MVC Architecture Swimlanes (Zero Outgoing Model Dependencies).*

### 3.2 Related Design Principles (SOLID)

The chosen GoF patterns reinforce core SOLID object-oriented design principles [2]:

- **Single Responsibility Principle (SRP):** Validation and immutable construction live exclusively in `Task.Builder`; persistence lives in `TaskStorage`; export serialization is isolated in adapter classes; and persistent auditing is delegated to `AuditFileLoggerObserver` rather than mixed into `TaskModel` or `TaskGuiController`.
- **Open/Closed Principle (OCP):** The **Command** pattern allows adding new reversible user actions (e.g., `BulkDeleteCommand` or `ArchiveCompletedCommand`) by introducing a new `Command` subclass without modifying `CommandHistory`. Similarly, adding a new export format requires only a new `TaskExporter` implementation.
- **Dependency Inversion Principle (DIP):** The **Observer** pattern inverts the Model-to-View notification dependency: `TaskModel` depends only on the Model-owned `TaskObserver` abstraction rather than concrete Swing `JFrame` classes, while high-level UI windows depend on `TaskObserver` and `TaskEvent`. Likewise, `TaskModel.exportTasks()` depends on `TaskExporter` rather than Apache Commons CSV or Google Gson, and `TaskController` depends on `TaskView` rather than `TaskConsoleView`. *(Note: `TaskController`, `TaskGuiController`, and the concrete commands intentionally depend on the concrete `TaskModel` class; extracting a `TaskOperations` interface is identified as a straightforward extension if Controller-to-Model decoupling is later required.)*

---

## 4. GoF Design Patterns Applied

Each subsection pairs the pattern's architectural justification with its **UML 2.5 class diagram**, **package structure**, **key pattern-defining code excerpts**, and a **design analysis with concrete trade-offs**. Complete source files are linked in Appendix B.

---

### 4.1 Creational Pattern: Builder (Task.Builder)

**Location:** Model layer (`com.todolist.model.Task.Builder`).

**Problem Solved:** A `Task` entity contains one mandatory field (`title`) and seven optional or defaulted fields (`id`, `description`, `priority`, `dueDate`, `category`, `tags`, `completed`). Validation invariants—rejecting blank titles, titles exceeding 200 characters, invalid ISO-8601 dates, negative identifiers, or blank tags—must execute in one centralized boundary before any instance exists.

**Rejected Alternative:** Telescoping constructors reduce readability and invite positional argument errors; public mutable setters allow partially initialized objects and compromise Undo/Redo snapshot integrity.

![Figure 2. Creational Pattern — Builder Class Diagram](UML_Class_Builder.png)

*Figure 2. Creational Pattern — Builder Class Diagram (Task.Builder Validation and Immutability).*

#### Code Structure (Builder Pattern)

```text
com.todolist.model
├── Priority.java          # Enum (LOW, MEDIUM, HIGH) used by Task and Builder
└── Task.java              # Immutable Product (private constructor, final fields)
    └── Task.Builder       # Static nested Builder (fluent API, Builder.from(), build() validation)
```

#### Key Excerpts (`Task.java`)

```java
// Task.java — Immutable Product & Private Constructor
public final class Task {
    private final int id;
    private final String title, description, category;
    private final Priority priority;
    private final LocalDate dueDate;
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
}
```

```java
// Task.Builder — Copy Factory & Centralized Validation in build()
public static Builder from(Task existing) {
    if (existing == null) throw new IllegalArgumentException("Existing task cannot be null.");
    return new Builder(existing.getTitle()).id(existing.getId())
            .description(existing.getDescription()).priority(existing.getPriority())
            .dueDate(existing.getDueDate()).category(existing.getCategory())
            .tags(existing.getTags()).completed(existing.isCompleted());
}

public Task build() {
    if (title == null || title.trim().isEmpty())
        throw new IllegalArgumentException("Task title cannot be null or blank.");
    String trimmedTitle = title.trim();
    if (trimmedTitle.length() > 200)
        throw new IllegalArgumentException("Task title cannot exceed 200 characters.");
    if (id < 0)       throw new IllegalArgumentException("Task ID cannot be negative.");
    if (priority == null) throw new IllegalArgumentException("Task priority cannot be null.");

    Set<String> normalizedTags = new LinkedHashSet<>();
    for (String rawTag : tags) {
        if (rawTag == null || rawTag.trim().isEmpty())
            throw new IllegalArgumentException("Task tags cannot contain null or blank values.");
        normalizedTags.add(rawTag.trim());
    }
    this.title = trimmedTitle;
    this.description = (description == null) ? "" : description.trim();
    this.category = (category == null || category.trim().isEmpty()) ? "General" : category.trim();
    this.tags.clear();
    this.tags.addAll(normalizedTags);
    return new Task(this);
}
```

#### Design Analysis & Trade-offs
- **Why it matters:** Combining `Task.Builder` with a private constructor and `Collections.unmodifiableList` ensures that every `Task` reference stored in `TaskModel`, pushed onto `CommandHistory`, or broadcast inside a `TaskEvent` is valid and immutable—eliminating aliasing bugs during Undo/Redo and cross-window EDT rendering. `Builder.from(Task)` makes creating modified copies concise (e.g., `TaskGuiController.editTask()` and `ToggleTaskStatusCommand`).
- **Trade-offs:** (1) Builder introduces field duplication between `Task` and `Task.Builder`, increasing boilerplate when adding new attributes. (2) Calling `build()` mutates the builder's own fields during normalization (analyzed in Section 6).

---

### 4.2 Structural Pattern: Adapter (CsvTaskExportAdapter & JsonTaskExportAdapter)

**Location:** Model boundary (`com.todolist.model.export`).

**Problem Solved:** Third-party libraries—Apache Commons CSV (`CSVPrinter`, `CSVFormat`) [4] and Google Gson (`Gson`) [5]—expose incompatible APIs that have no awareness of `Task` or Java 21 `LocalDate` serialization constraints.

**Rejected Alternative:** Hand-written CSV string concatenation mixes formatting into `TaskModel` and breaks on embedded commas or double quotes; calling third-party APIs inside the Controller tightly couples control logic to external vendors.

**Adapter vs. Strategy Clarification:** Although `TaskExporter` is a domain interface designed by our team rather than a pre-existing legacy interface, `CsvTaskExportAdapter` and `JsonTaskExportAdapter` genuinely fulfill the **Object Adapter** pattern because each class wraps an incompatible external library (`CSVPrinter`/`CSVFormat` and `Gson`) and translates `Task` objects into each library's native data model (record arrays vs. ordered `Map` structures). At runtime, because the Controller can swap between multiple `TaskExporter` implementations polymorphically, the interface also serves a **Strategy-like** role at the call site—a common structural/behavioral overlap in real-world Java systems.

![Figure 3. Structural Pattern — Adapter Class Diagram](UML_Class_Adapter.png)

*Figure 3. Structural Pattern — Adapter Class Diagram (TaskExporter with Apache Commons CSV and Google Gson).*

#### Code Structure (Adapter Pattern)

```text
com.todolist.model.export
├── TaskExporter.java            # Target Interface expected by TaskModel
├── CsvTaskExportAdapter.java    # Object Adapter wrapping Apache Commons CSV (CSVPrinter / CSVFormat)
└── JsonTaskExportAdapter.java   # Object Adapter wrapping Google Gson (Gson / GsonBuilder)
```

#### Key Excerpts (`TaskExporter`, `CsvTaskExportAdapter`, `JsonTaskExportAdapter`)

```java
// TaskExporter.java — Target Interface
public interface TaskExporter {
    String export(List<Task> tasks) throws IOException;
    String getFormatName();
    String getFileExtension();
}
```

```java
// CsvTaskExportAdapter.java — Adapting Apache Commons CSV (CSVPrinter)
@Override
public String export(List<Task> tasks) throws IOException {
    if (tasks == null) throw new IllegalArgumentException("Tasks list cannot be null.");
    StringWriter out = new StringWriter();
    try (CSVPrinter printer = new CSVPrinter(out, csvFormat)) {
        for (Task task : tasks) {
            printer.printRecord(
                    task.getId(), task.getTitle(), task.getDescription(),
                    task.getPriority().name(),
                    task.getDueDate() != null ? task.getDueDate().toString() : "",
                    task.getCategory(), String.join("; ", task.getTags()),
                    task.isCompleted() ? "COMPLETED" : "PENDING");
        }
    }
    return out.toString();
}
```

```java
// JsonTaskExportAdapter.java — Adapting Google Gson (Java 21 LocalDate mapping)
@Override
public String export(List<Task> tasks) {
    if (tasks == null) throw new IllegalArgumentException("Tasks list cannot be null.");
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
```

#### Design Analysis & Trade-offs
- **Why it matters:** Isolating Commons CSV and Gson behind `TaskExporter` keeps `TaskModel.exportTasks()` vendor-agnostic, delegates RFC 4180 CSV escaping for embedded commas and quotes to Apache Commons CSV, and avoids Java 21 reflective access errors on `java.time.LocalDate` inside Gson by explicitly projecting tasks into `LinkedHashMap` records.
- **Trade-offs:** (1) Returning a single `String` from `export(List<Task>)` buffers the entire output in memory, which fits desktop task lists well but would require a streaming `Writer` signature for tens of thousands of records. (2) Both adapters hardcode their output columns/fields rather than accepting user-selected schemas.

---

### 4.3 Behavioral Pattern: Command (Command & CommandHistory)

**Location:** Controller layer (`com.todolist.controller.command`), with `TaskModel` acting as Receiver.

**Problem Solved:** Users require reliable multi-step Undo and Redo across additions, edits, status toggles, and deletions, including restoring deleted tasks at their exact prior index and preserving original task IDs.

**Rejected Alternative:** Deep-cloning the entire task list on every edit wastes memory; a monolithic `switch` statement in the Controller scatters reversal logic and violates the Open/Closed Principle [2].

![Figure 4. Behavioral Pattern — Command Class Diagram](UML_Class_Command.png)

*Figure 4. Behavioral Pattern — Command Class Diagram (CommandHistory Undo/Redo Architecture).*

#### Code Structure (Command Pattern)

```text
com.todolist.controller.command
├── Command.java                  # Command Interface (execute, undo, getDescription)
├── CommandHistory.java           # Invoker managing undoStack & redoStack (peek-before-pop in v1.1.0)
├── AddTaskCommand.java           # Concrete Command: adds task / restores exact ID on redo
├── EditTaskCommand.java          # Concrete Command: swaps updated & previous immutable snapshots
├── ToggleTaskStatusCommand.java  # Concrete Command: flips completion status via Task.Builder.from()
└── DeleteTaskCommand.java        # Concrete Command: deletes task & restores exact index on undo
```

#### Key Excerpts (`Command`, `CommandHistory`, `DeleteTaskCommand`)

```java
// Command.java & CommandHistory.java — Peek-Before-Pop Stack Safety (v1.1.0)
public interface Command {
    void execute();
    void undo();
    String getDescription();
}

public class CommandHistory {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void executeCommand(Command command) {
        if (command == null) throw new IllegalArgumentException("Command cannot be null.");
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public Optional<String> undo() {
        if (undoStack.isEmpty()) return Optional.empty();
        Command command = undoStack.peek();
        command.undo();
        undoStack.pop();
        redoStack.push(command);
        return Optional.of(command.getDescription());
    }

    public Optional<String> redo() {
        if (redoStack.isEmpty()) return Optional.empty();
        Command command = redoStack.peek();
        command.execute();
        redoStack.pop();
        undoStack.push(command);
        return Optional.of(command.getDescription());
    }
}
```

```java
// DeleteTaskCommand.java — Representative Concrete Command (Exact Index Restoration)
public class DeleteTaskCommand implements Command {
    private final TaskModel model;
    private final int taskId;
    private Task deletedTask;
    private int originalIndex = -1;

    @Override
    public void execute() {
        int index = model.indexOfTask(taskId);
        Optional<Task> removed = model.deleteTask(taskId);
        if (removed.isEmpty() || index < 0)
            throw new IllegalArgumentException("Task with ID #" + taskId + " was not found.");
        this.deletedTask = removed.get();
        this.originalIndex = index;
    }

    @Override
    public void undo() {
        if (deletedTask != null) model.restoreTaskAt(deletedTask, originalIndex);
    }
}
```

#### Design Analysis & Trade-offs
- **Why it matters:** Because `Task` is immutable, each concrete command stores only a lightweight delta (`previousTask`, `deletedTask` + `originalIndex`, or `addedTask` + `addedIndex`) instead of cloning the full repository. In v1.1.0, `undo()` and `redo()` peek before popping so an exception inside a command cannot silently lose history, while `executeCommand()` pushes only after `execute()` succeeds and clears `redoStack` to preserve chronological consistency.
- **Trade-offs:** (1) Every new mutable user operation requires a dedicated `Command` class, slightly increasing class count. (2) `undoStack` remains unbounded in memory (tracked as an open limitation in Section 6).

---

### 4.4 Behavioral Pattern: Observer (TaskSubject, TaskObserver, TaskEvent, AuditFileLoggerObserver & 3 Swing Windows)

**Location:** Contracts and persistent logger in `com.todolist.model.observer`; Concrete Subject in `TaskModel`; three GUI Concrete Observers in `com.todolist.view.swing`.

**Problem Solved:** Whenever any mutation or Undo/Redo alters `TaskModel`, four independent subsystems must react immediately: (1) `TaskManagerFrame` refreshes the main task table and Undo/Redo button states; (2) `LiveStatsDashboardFrame` recalculates Total, Completed, Pending, High-Priority, Overdue KPIs, completion percentage, and category counts; (3) `ActivityAlertsFrame` streams the live event feed and updates overdue/high-priority alert banners; and (4) `AuditFileLoggerObserver` appends a timestamped line to `task_audit.log` on disk. Under strict MVC, `TaskModel` must not import any Swing window or controller.

**Rejected Alternatives:**
- *Manual cross-window refresh calls in the Controller:* Introduces tight coupling between independent windows and mixes disk auditing into UI control logic.
- *Periodic timer polling from each Swing window:* Wastes CPU cycles, introduces visible latency, and fails to capture transient events (such as Undo/Redo) reliably for persistent auditing.

![Figure 5. Behavioral Pattern — UML 2.5 Observer Class Diagram](UML_Class_Observer.png)

*Figure 5. Behavioral Pattern — UML 2.5 Observer Class Diagram (TaskModel Subject, TaskEvent Payload, AuditFileLoggerObserver, and 3 Swing Windows).*

#### Code Structure (Observer Pattern)

```text
com.todolist.model
├── TaskModel.java                     # Concrete Subject (implements TaskSubject, isolated broadcast in v1.1.0)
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

#### Key Excerpts (Subject Broadcast, Disk Audit Observer, and EDT-Safe Swing Observer)

```java
// TaskModel.java — Concrete Subject with Per-Observer Exception Isolation (v1.1.0)
@Override
public void notifyObservers(TaskEvent event) {
    if (event == null) throw new IllegalArgumentException("TaskEvent cannot be null.");
    lastNotificationErrors.clear();
    for (TaskObserver observer : new ArrayList<>(observers)) {
        try {
            observer.onTasksChanged(event);
        } catch (RuntimeException ex) {
            lastNotificationErrors.add(ex);
        }
    }
}
```

```java
// AuditFileLoggerObserver.java — Concrete Observer #4 (Persistent Disk Logger)
@Override
public void onTasksChanged(TaskEvent event) {
    if (event == null) return;
    String line = event.formatLogLine();
    recordedEntries.add(line);
    try {
        Path parent = logFilePath.getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.writeString(logFilePath, line + System.lineSeparator(),
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        this.lastError = null;
    } catch (IOException e) {
        this.lastError = "Failed to write audit log: " + e.getMessage();
    }
}
```

```java
// LiveStatsDashboardFrame.java — Concrete Swing Observer (EDT-Safe UI Refresh)
@Override
public void onTasksChanged(TaskEvent event) {
    Runnable updateUi = () -> updateMetrics(event.getSnapshot());
    if (SwingUtilities.isEventDispatchThread()) {
        updateUi.run();
    } else {
        SwingUtilities.invokeLater(updateUi);
    }
}
```

#### Design Analysis & Trade-offs
- **Why it matters:** Passing an immutable `TaskEvent` push payload (`EventType`, timestamp, affected `Task`, and unmodifiable `snapshot`) ensures every observer reads a consistent point-in-time state without calling back into `TaskModel`. Iterating over `new ArrayList<>(observers)` safely permits dynamic unsubscription during notification, and wrapping each callback in `try/catch (RuntimeException)` (v1.1.0) ensures that a `RuntimeException` in one observer cannot block sibling windows or the audit log—while avoiding `System.err` so `MvcArchitectureTest` remains satisfied. Any caller holding a `TaskModel` reference can inspect failures from the most recent broadcast via `getLastNotificationErrors()`; the list is cleared at the start of each new `notifyObservers()` call so stale errors do not accumulate. Currently, this accessor is verified in `TaskObserverTest`, while surfacing observer errors in the Swing status bar or an alert dialog remains future work.
- **Trade-offs:** (1) Push-style full snapshots (`event.getSnapshot()`) simplify observer logic and thread safety, but pass the full list on every mutation rather than incremental diffs. (2) `AuditFileLoggerObserver` still writes synchronously on the calling thread (analyzed in Section 6).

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

## 5. Dynamic Behavioral Modeling (UML 2.5 Sequence Diagrams)

To complement the static class diagrams in Section 4, Figures 6a, 6b, and 7 trace runtime collaboration across the Controller, Command History, Model Subject, and all four Observers.

### 5.1 Observer Broadcast on Task Edit

For readability, the edit-and-broadcast interaction is split into two focused diagrams. First (Figure 6a), when the user submits the Edit Task dialog in `TaskManagerFrame`, `TaskGuiController.editTask()` retrieves the existing task via `TaskModel.findTaskById()`, constructs a validated immutable copy using `Task.Builder.from(existing)`, wraps it in an `EditTaskCommand`, and passes it to `CommandHistory.executeCommand()`. Second (Figure 6b), after `TaskModel.replaceTask()` persists the change, `notifyObservers()` iterates sequentially over a defensive copy of the registered observers in registration order (`Main.java`): `AuditFileLoggerObserver` appends to `task_audit.log` first on the calling thread, followed by the three Swing windows, each checking `SwingUtilities.isEventDispatchThread()` to update directly on the EDT or dispatch via `SwingUtilities.invokeLater()`.

![Figure 6a. UML 2.5 Sequence Diagram — Task Edit Command Execution](fig6a_seq_edit_command.png)

*Figure 6a. UML 2.5 Sequence Diagram — Task Edit Command Execution (`TaskManagerFrame` to `TaskModel`).*

![Figure 6b. UML 2.5 Sequence Diagram — Sequential Observer Broadcast and EDT Dispatch](fig6b_seq_observer_broadcast.png)

*Figure 6b. UML 2.5 Sequence Diagram — Sequential Observer Broadcast and Swing EDT Dispatch (`AuditFileLoggerObserver` and 3 Swing Frames).*

### 5.2 Command Undo Flow with Event Broadcast

When the user clicks Undo, `TaskManagerFrame.handleUndo()` delegates to `TaskGuiController.undo()` and `CommandHistory.undo()`. `CommandHistory` peeks the top `EditTaskCommand` on `undoStack` and invokes `command.undo()`, which restores `previousTask` via `TaskModel.replaceTask()`. That model mutation triggers the same sequential `TaskEvent(UPDATED)` broadcast to all four observers. Once `command.undo()` returns without throwing, `CommandHistory` pops the command and pushes it onto `redoStack`, and `TaskManagerFrame.handleUndo()` refreshes the Undo/Redo button states.

![Figure 7. UML 2.5 Sequence Diagram — Command Undo Reversal and Automatic Observer Synchronization](fig7_seq_command_undo.png)

*Figure 7. UML 2.5 Sequence Diagram — Command Undo Reversal and Automatic Observer Synchronization.*

---

## 6. Design Trade-offs & Limitations

A post-release review of the `v1.0.0` submission surfaced five concrete limitations. The first two were addressed during **v1.1.0 post-review hardening** on `main` with dedicated JUnit 5 regression tests; the remaining three are documented with their runtime impact and planned remediations in Table 3.

**Table 3.** Identified Implementation Limitations, Status, Runtime Impact, and Concrete Fixes.

| # | Limitation | Status | Runtime Impact | Concrete Fix |
| :-: | :--- | :---: | :--- | :--- |
| **1** | **Unprotected observer loop (`TaskModel.notifyObservers`)** | **Resolved in v1.1.0** | Previously, one throwing observer aborted the loop and left sibling windows and `task_audit.log` out of sync. | Wrapped each `observer.onTasksChanged(event)` in `try/catch (RuntimeException)` and recorded errors in `getLastNotificationErrors()` (cleared on each broadcast, verified in `TaskObserverTest`; UI surfacing is future work). |
| **2** | **Eager stack pop in `CommandHistory.undo()` / `redo()`** | **Resolved in v1.1.0** | Previously, an exception during `undo()` or `execute()` permanently lost the popped command from history. | Switched to `peek()` before invoking `undo()` / `execute()`, popping and pushing only after success (verified by `CommandHistoryTest`). |
| **3** | **Self-mutating `Task.Builder.build()`** | Open | Reusing a `Builder` across multiple `build()` calls carries over normalized fields/tags as a side effect. | Compute normalized local variables inside `build()` and pass them to a package-private `Task(...)` constructor without mutating `Builder` fields. |
| **4** | **Unbounded `undoStack` in `CommandHistory`** | Open | Long sessions retain immutable `Task` snapshots indefinitely, causing linear memory growth. | Add a configurable `maxHistorySize` (e.g., 100) and evict via `undoStack.removeLast()` when exceeded. |
| **5** | **Synchronous disk I/O on Swing EDT (`AuditFileLoggerObserver`)** | Open | Slow disks or cloud-synced folders can briefly stall the Swing EDT during `Files.writeString(...)`. In our test environment, the project's storage and audit log reside inside a OneDrive-synchronized workspace (as seen in Figure 8's status bar), making this cloud-sync contention scenario directly relevant in practice. | Offload disk appends to `Executors.newSingleThreadExecutor()` to preserve ordering without blocking the EDT. |

---

## 7. GitHub Engineering Workflow & DevOps Utilities

To complement clean object-oriented design with modern software engineering practices, the public repository (`https://github.com/Mohamed1slem/todo-list`) integrates **four core GitHub utilities** that automate quality gates, standardize collaboration, and version formal deliverables. Table 4 summarizes each utility and its concrete artifact in the repository.

**Table 4.** Four GitHub Engineering Utilities Configured in `Mohamed1slem/todo-list`.

| # | GitHub Utility | Repository Artifact / Evidence | Engineering Purpose |
| :-: | :--- | :--- | :--- |
| **1** | **GitHub Actions CI** | `.github/workflows/ci.yml` (`Java 21 CI (Maven & JUnit 5)`) + live README status badge | Automatically checks out the code on `ubuntu-latest`, provisions Temurin JDK 21 with Maven caching, and runs `mvn -B test`, executing all 24 JUnit 5 tests across 5 suites (including the 2 `MvcArchitectureTest` checks) on every push and Pull Request targeting `main`. |
| **2** | **GitHub Issues & Templates** | `.github/ISSUE_TEMPLATE/bug_report.md`, `.github/ISSUE_TEMPLATE/feature_request.md`, closed Issues `#1` & `#2` | Standardizes defect reporting and enhancement proposals by requiring affected MVC layers, reproduction steps, and `MvcArchitectureTest` acceptance criteria. |
| **3** | **Pull Requests & PR Template** | `.github/PULL_REQUEST_TEMPLATE.md`, merged PR `#3` (`feature/github-ci-and-docs` -> `main`) | Enforces a feature-branch review workflow with a mandatory verification checklist (JDK 21 build, JUnit 5 pass, strict MVC isolation, documentation sync) and automatic issue closure (`Closes #1`, `Closes #2`). |
| **4** | **Semantic Versioning (SemVer) Releases** | Release `v1.0.0 — Lab 01 Final Submission` (followed by `v1.1.0` post-review hardening on `main`) | Publishes an immutable, semantically versioned baseline snapshot of the Lab 01 deliverable for grading and archival. |

---

## 8. Verification, Build, and Automated Test Results

The project compiles under JDK 21 (`compile.bat` / Maven) and is verified locally via `test.bat` as well as remotely in GitHub Actions CI (`mvn -B test`) across 24 automated JUnit 5 tests [6]. Table 5 reports the test suite breakdown.

**Table 5.** Automated JUnit 5 Test Suite Results (`test.bat` & GitHub Actions CI, JDK 21).

| Test Suite | Passed / Total | Verified Behavior |
| :--- | :---: | :--- |
| `TaskBuilderTest` | 5 / 5 | Default values, optional fields, validation rejections, tag immutability, `Builder.from()` |
| `CommandHistoryTest` | 7 / 7 | Add/Edit/Toggle/Delete execute, undo, redo, index/ID restoration, redo stack clearing, failed command safety, stack preserved after a failing undo (v1.1.0) |
| `TaskExporterAdapterTest` | 3 / 3 | Commons CSV RFC 4180 escaping, Gson JSON formatting, adapter swapping, UTF-8 file export |
| `TaskObserverTest` | 7 / 7 | Typed `TaskEvent` broadcasts, automatic Undo/Redo notifications, persistent `AuditFileLoggerObserver` disk writes, unsubscribe, duplicate guard, failed mutation safety, failing-observer isolation (v1.1.0) |
| `MvcArchitectureTest` | 2 / 2 | Zero View/Controller imports or `System.out`/`System.err` calls in Model; Controller has no `TaskConsoleView` reference or direct console printing *(verified via source-file inspection)* |
| **Total** | **24 / 24** | **0 failed, 0 skipped** |

Note that `TaskObserverTest` covers both failed model mutations (`failedDeleteOrReplaceDoesNotNotifyObservers`, verifying no spurious events on invalid mutations) and failing-observer isolation (`throwingObserverDoesNotBlockSubsequentObservers`, added in v1.1.0).

Sample persistent audit log output written automatically by `AuditFileLoggerObserver` during a `TaskObserverTest` run (separate from the interactive GUI session shown in Figure 10):

```text
[2026-12-06 19:25:43] [ADDED] Task #1 added: "Audit Me" (Total tasks: 1)
[2026-12-06 19:25:43] [DELETED] Task #1 deleted: "Audit Me" (Total tasks: 0)
```

---

## 9. Runtime Evidence

Figures 8 through 13 document the live multi-window Swing application, reversible Undo/Redo synchronization, persistent disk auditing, GitHub Actions CI execution, local JUnit 5 verification, and exported CSV/JSON outputs.

As shown in Figure 8, launching `project\run.bat` opens `TaskManagerFrame`, `LiveStatsDashboardFrame`, and `ActivityAlertsFrame` side by side. All three windows subscribe to the same `TaskModel` subject and remain synchronized through `TaskEvent` broadcasts without holding references to one another.

![Figure 8. Live Multi-Window Swing Application Showing Real-Time Observer Synchronization](fig8_three_windows.png)

*Figure 8. Live Multi-Window Swing Application Showing Real-Time Observer Synchronization Across Three Independent Frames.*

Figure 9 illustrates Undo of a task edit managed by `CommandHistory`: after editing Task `#16` to `"islem"`, clicking Undo restores its previous title (`"ggg"`), enables the `Redo` button, and updates the live activity stream across all windows automatically. *(Exact middle-row index restoration after deletion is verified programmatically in `CommandHistoryTest.deleteTaskCommandRestoresTaskAtExactOriginalIndex()`.)*

![Figure 9. Before-and-After Undo of an Edit on Task #16](fig9_undo_redo.png)

*Figure 9. Before-and-After Undo of an Edit on Task `#16`, Restoring the Previous State and Enabling Redo Across All Windows.*

Figure 10 reproduces an excerpt from `project/task_audit.log` written automatically by `AuditFileLoggerObserver`, showing timestamped `[ADDED]`, `[UPDATED]`, `[DELETED]`, and `[RESTORED]` entries.

![Figure 10. Excerpt from project/task_audit.log](fig10_audit_log.png)

*Figure 10. Persistent Audit Log Written to `project/task_audit.log` by `AuditFileLoggerObserver` (formatted excerpt reproduced from actual log file).*

Figures 11 and 12 verify automated quality checks remotely in GitHub Actions (`Java 21 CI — Maven & JUnit 5` on `ubuntu-latest` with Temurin JDK 21) and locally via `test.bat`.

![Figure 11. Passing GitHub Actions CI Workflow Run](fig11_github_actions_ci.png)

*Figure 11. Passing GitHub Actions CI Workflow Run on `Mohamed1slem/todo-list`.*

![Figure 12. Local JUnit 5 Execution Output from project\test.bat](fig12_junit_output.png)

*Figure 12. Local JUnit 5 Execution via `project\test.bat` Confirming 24 / 24 Passing Tests, 0 Failed, 0 Skipped (formatted from actual terminal output).*

Finally, Figure 13 shows side-by-side outputs exported from the same `tasks_data.json` state (Tasks `#13`–`#16`) by `CsvTaskExportAdapter` (Apache Commons CSV with RFC 4180 escaping) and `JsonTaskExportAdapter` (Google Gson pretty-printed JSON).

![Figure 13. Matching CSV and JSON Exports](fig13_export_samples.png)

*Figure 13. Matching `tasks_export.csv` and `tasks_export.json` Outputs Exported from the Same Task Collection (IDs `#13`–`#16`, excerpt formatted from actual exported files).*

---

## 10. Conclusion

Building the To-Do List Management System under strict MVC and four GoF design patterns demonstrated how architectural boundaries pay off in testability and extensibility. Enforcing zero Model-to-UI imports via `MvcArchitectureTest` forced every cross-cutting requirement—live KPIs, overdue alerts, and disk auditing—through the Model-owned `TaskObserver` contract, demonstrating that multiple independent Swing windows and non-UI subscribers can stay synchronized without any cross-window refresh calls in `TaskGuiController`. Pairing this architecture with four GitHub engineering utilities (Actions CI, Issue templates, PR workflow, and Semantic Versioning Releases) turned static lab code into a continuously verified deliverable with 24/24 passing tests.

The hardest engineering challenges were: (1) preserving exact task IDs and list indices during multi-step Undo/Redo without abandoning `Task` immutability—solved by pairing `Task.Builder.from()` with `TaskModel.restoreTaskAt()`; (2) ensuring Swing Event Dispatch Thread safety across three concurrent windows while keeping `TaskModel` free of `javax.swing` imports; and (3) serializing Java 21 `LocalDate` fields cleanly through Google Gson without triggering JDK module reflection errors. Critically auditing the `v1.0.0` release also motivated two post-review hardening improvements on `main`—observer exception isolation and peek-before-pop undo/redo safety—while leaving three documented items (pure `build()`, bounded history, and asynchronous audit logging) as a clear roadmap for future iterations.

---

## 11. Recommendations and Next Steps

1. **Complete Remaining Hardening Items:** Address the three open items in Table 3—side-effect-free `Task.Builder.build()`, bounded `CommandHistory` capacity, and single-threaded async disk logging in `AuditFileLoggerObserver`.
2. **Database Persistence Adapter:** Introduce a `TaskStorage` interface implementation backed by SQLite alongside JSON file storage for larger task volumes.
3. **Automated GUI Testing:** Integrate AssertJ Swing or headless EDT verification tests into `.github/workflows/ci.yml` to validate table rendering and dialog workflows automatically.

---

## 12. References (IEEE)

[1] E. Gamma, R. Helm, R. Johnson, and J. Vlissides, *Design Patterns: Elements of Reusable Object-Oriented Software*. Reading, MA, USA: Addison-Wesley, 1994.

[2] E. Freeman and E. Robson, *Head First Design Patterns: Building Extensible and Maintainable Object-Oriented Software*, 2nd ed. Sebastopol, CA, USA: O'Reilly Media, 2020.

[3] Oracle Corporation, "Concurrency in Swing — The Event Dispatch Thread," *The Java Tutorials*, 2024. [Online]. Available: https://docs.oracle.com/javase/tutorial/uiswing/concurrency/dispatch.html

[4] Apache Software Foundation, "Apache Commons CSV 1.10.0 Documentation," 2023. [Online]. Available: https://commons.apache.org/proper/commons-csv/

[5] Google LLC, "Gson 2.11.0 User Guide," 2024. [Online]. Available: https://github.com/google/gson

[6] JUnit Team, "JUnit 5 User Guide (Version 5.11.0)," 2024. [Online]. Available: https://junit.org/junit5/docs/current/user-guide/

---

## 13. Appendix A: Build, Execution, and Project Structure

- **Compile:** `project\compile.bat` (JDK 21 `javac`, UTF-8, outputs to `target\classes` and `target\test-classes`)
- **Run Automated Tests:** `project\test.bat` or `mvn -B test` (executes all 24 JUnit 5 tests)
- **Launch Multi-Window Swing GUI:** `project\run.bat` (opens `TaskManagerFrame`, `LiveStatsDashboardFrame`, and `ActivityAlertsFrame` side-by-side and logs events to `task_audit.log`)
- **Launch Optional Console Mode:** `java -cp "target\classes;lib\commons-csv-1.10.0.jar;lib\gson-2.11.0.jar" com.todolist.Main --cli`

---

## 14. Appendix B: Full Source Code Reference (GitHub Links)

To keep the main body focused on architectural analysis, full listings of boilerplate getters, Swing layout setup, and repetitive command classes are hosted in the public repository (`https://github.com/Mohamed1slem/todo-list`):

- **Builder Pattern:** `project/src/main/java/com/todolist/model/Task.java`, `Priority.java`
- **Adapter Pattern:** `project/src/main/java/com/todolist/model/export/TaskExporter.java`, `CsvTaskExportAdapter.java`, `JsonTaskExportAdapter.java`
- **Command Pattern:** `project/src/main/java/com/todolist/controller/command/Command.java`, `CommandHistory.java`, `AddTaskCommand.java`, `EditTaskCommand.java`, `ToggleTaskStatusCommand.java`, `DeleteTaskCommand.java`
- **Observer Pattern:** `project/src/main/java/com/todolist/model/TaskModel.java`, `model/observer/TaskSubject.java`, `TaskObserver.java`, `TaskEvent.java`, `AuditFileLoggerObserver.java`, `view/swing/TaskManagerFrame.java`, `LiveStatsDashboardFrame.java`, `ActivityAlertsFrame.java`
- **Architecture & Unit Tests:** `project/src/test/java/com/todolist/MvcArchitectureTest.java`, `TaskBuilderTest.java`, `CommandHistoryTest.java`, `TaskExporterAdapterTest.java`, `TaskObserverTest.java`
