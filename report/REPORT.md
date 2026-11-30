# Lab Report: Lab 01 — MCLDP Design Patterns & MVC Architecture

**University:** Abdelhamid Mehri University, Constantine 2  
**Faculty:** Faculty of NTIC, TLSI Department  
**Program:** Master 1 Software Engineering  
**Course:** Software Design Methods and Design Patterns (MCLDP)  
**Academic Year:** 2026–2027  
**Student Names:** Khimkhem Mohamed Islem & Mechiakh Mohamed Ouassim  
**Group:** Group 2  
**Repository URL:** https://github.com/Mohamed1slem/todo-list  

---

## 1. Description of the Application

The application is an interactive command-line **To-Do List Management System** written in **Java 21** following the **Model-View-Controller (MVC)** architectural pattern. Domain data, JSON persistence, external format adapters, observer interfaces, console UI, live statistics, and reversible user commands are cleanly separated into dedicated packages.

### Main Features
- **Add Task:** Create validated tasks with a required title and optional description, priority (`LOW`, `MEDIUM`, `HIGH`), ISO due date (`YYYY-MM-DD`), category, and deduplicated tags.
- **Edit & Toggle Tasks:** Update any attribute of an existing task or switch completion status between pending and completed.
- **Delete & Filter Tasks:** Remove tasks by numeric ID and filter tasks by status, priority, or category.
- **Undo & Redo with Command History:** Reverse or reapply any mutating action (add, edit, status toggle, delete) and inspect both undo and redo stacks.
- **Classic MVC Auto-Sync (Observer):** Whenever `TaskModel` changes (via Add, Edit, Toggle, Delete, Undo, or Redo), it automatically broadcasts an immutable snapshot to `TaskConsoleView` (re-rendering the list) and `TaskStatsObserver` (updating live totals and high-priority counts).
- **CSV & JSON Export:** Export tasks to `tasks_export.csv` (using Apache Commons CSV) or `tasks_export.json` (using Google Gson).
- **Persistence:** `TaskStorage(Path)` loads tasks from `tasks_data.json` on startup and writes changes after every mutation; `TaskStorage()` runs in memory for isolated unit tests.

---

## 2. MVC Architecture and Layer Distribution

| MVC Layer | Classes / Interfaces | Responsibilities & Dependency Rules |
| :--- | :--- | :--- |
| **Model** (`com.todolist.model`) | `Task`, `Task.Builder`, `Priority`, `TaskModel`, `TaskStorage`, `TaskSubject`, `TaskObserver`, `TaskExporter`, `CsvTaskExportAdapter`, `JsonTaskExportAdapter` | Owns domain entities, validation, filtering, JSON file storage, export adapters, and Observer broadcasting. Imports nothing from `view` or `controller` and performs zero console printing. |
| **View** (`com.todolist.view`) | `TaskView` (interface), `TaskConsoleView`, `TaskStatsObserver` | Renders menus, task tables, live stats summaries, command history, and export output; reads terminal input; implements `TaskObserver` to react automatically to Model changes. |
| **Controller** (`com.todolist.controller`) | `TaskController`, `Command`, `CommandHistory`, `AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand` | Translates user choices from `TaskView` into `Command` executions on `TaskModel` via `CommandHistory`. Relies on Model Observer broadcasts rather than manual view-refresh calls after mutations, and depends only on `TaskView`. |

---

## 3. Design Patterns Used

### 3.1 Creational Pattern: Builder (`Task.Builder`)

**Where it is applied:** Creation and immutable copying of `Task` objects (`com.todolist.model.Task.Builder`).

**Problem solved:** A `Task` has one required field (`title`) and seven optional or defaulted fields (`id`, `description`, `priority`, `dueDate`, `category`, `tags`, `completed`). Validation rules—rejecting blank titles, titles exceeding 200 characters, invalid ISO dates, negative IDs, or blank tags—must run in one place before an object becomes usable.

**Simpler alternative rejected and why:** A multi-parameter constructor (`new Task(0, "Title", "", Priority.MEDIUM, null, "General", List.of(), false)`) is hard to read and easy to call with swapped arguments. Public setters on a mutable `Task` allow half-initialized or invalid objects to exist before validation completes and break Undo/Redo snapshot safety.

**How it is implemented:** `Task` is immutable (`private final` fields, unmodifiable tag list, private constructor). Its nested `Task.Builder` requires `title`, offers fluent optional setters and `Builder.from(Task)` for edited copies, and validates every invariant inside `build()`:

```java
Task task = new Task.Builder("Review GoF Design Patterns slides")
        .description("Study Builder, Adapter, Command, and Observer patterns")
        .priority(Priority.HIGH)
        .dueDate("2026-11-30")
        .category("University")
        .tags(List.of("mcldp", "slides"))
        .build();
```

**Where it sits in MVC:** Model layer (`com.todolist.model`).

---

### 3.2 Structural Pattern: Adapter (`CsvTaskExportAdapter` & `JsonTaskExportAdapter`)

**Where it is applied:** Exporting the task list to CSV and JSON files (`com.todolist.model.export`).

**Problem solved:** External libraries—**Apache Commons CSV** (`CSVPrinter`, `CSVFormat`) and **Google Gson** (`Gson`)—work with raw arrays, maps, and strings, and have no knowledge of `Task` or Java 21 `LocalDate` serialization constraints. The application needs its own `TaskExporter` interface.

**Simpler alternative rejected and why:** Building CSV strings manually in `TaskModel` mixes formatting concerns into business logic and fails when titles or descriptions contain commas, double quotes, or line breaks. Calling `CSVPrinter` or `Gson` directly inside `TaskController` couples the controller to third-party APIs. Modifying those libraries directly is impossible because we do not own them.

**How it is implemented:** `TaskExporter` defines `export(List<Task>)`, `getFormatName()`, and `getFileExtension()`. `CsvTaskExportAdapter` translates each `Task` into columns passed to `CSVPrinter` for RFC 4180 quoting; `JsonTaskExportAdapter` maps each `Task` to an ordered map (with ISO-formatted `dueDate`) passed to `Gson`:

```java
try (CSVPrinter printer = new CSVPrinter(out, csvFormat)) {
    for (Task task : tasks) {
        printer.printRecord(task.getId(), task.getTitle(), task.getDescription(),
                task.getPriority().name(),
                task.getDueDate() != null ? task.getDueDate().toString() : "",
                task.getCategory(), String.join("; ", task.getTags()),
                task.isCompleted() ? "COMPLETED" : "PENDING");
    }
}
```

**Where it sits in MVC:** Model boundary (`com.todolist.model.export`). The controller only selects which exporter instance to pass to `TaskModel.exportTasksToFile(...)`.

---

### 3.3 Behavioral Pattern: Command (`Command`, `CommandHistory` & 4 Concrete Commands)

**Where it is applied:** All mutating actions—`AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand`—managed by `CommandHistory`.

**Problem solved:** Users must be able to undo and redo additions, edits, status toggles, and deletions cleanly, restoring deleted tasks at their exact original position and restoring prior field values.

**Simpler alternative rejected and why:** Cloning the full task list before each command wastes memory and leaks storage concerns into the controller. Implementing undo via a large `switch`/`if-else` per action type inside `TaskController` scatters reverse logic, duplicates stack management, and becomes difficult to extend or test.

**How it is implemented:** `Command` defines `execute()`, `undo()`, and `getDescription()`. Each concrete command saves only the minimal state needed to reverse itself, while `CommandHistory` manages `undoStack` and `redoStack` (pushing only after `execute()` succeeds and clearing `redoStack` when a new command executes):

```java
public void execute() {
    int index = model.indexOfTask(taskId);
    Optional<Task> removed = model.deleteTask(taskId);
    if (removed.isEmpty() || index < 0) throw new IllegalArgumentException("Not found");
    this.deletedTask = removed.get();
    this.originalIndex = index;
}
public void undo() {
    if (deletedTask != null) model.restoreTaskAt(deletedTask, originalIndex);
}
```

**Where it sits in MVC:** Controller layer (`com.todolist.controller.command`), with `TaskModel` acting as the Receiver.

---

### 3.4 Behavioral Pattern: Observer (`TaskSubject`, `TaskObserver`, `TaskConsoleView` & `TaskStatsObserver`)

**Where it is applied:** Classic MVC Model-to-View synchronization (`com.todolist.model.observer`, `TaskModel`, and `com.todolist.view`).

**Problem solved:** In textbook MVC, whenever the Model changes state—whether from Add, Edit, Toggle, Delete, Undo, or Redo—multiple presentation components (the main task list view and secondary summary panels) must update automatically without forcing the Controller to manually call every view, and without introducing direct imports from Model to View.

**Simpler alternative rejected and why:** Leaving manual `refreshView()` calls after every handler in `TaskController` couples the controller to view-refresh timing, risks stale screens if a mutation happens from another path or Undo/Redo, and fails to support secondary listeners like `TaskStatsObserver`. Importing `TaskConsoleView` directly inside `TaskModel` breaks strict MVC dependency isolation.

**How it is implemented:** `TaskSubject` and `TaskObserver` are defined inside `com.todolist.model.observer`. `TaskModel` implements `TaskSubject` and calls `notifyObservers(...)` with an immutable snapshot inside `addTask`, `restoreTaskAt`, `deleteTask`, and `replaceTask`. Both `TaskConsoleView` and `TaskStatsObserver` implement `TaskObserver` and are attached in `Main.java` (`model.addObserver(view); model.addObserver(statsObserver);`):

```java
@Override
public void notifyObservers(String eventMessage) {
    List<Task> snapshot = storage.findAll();
    for (TaskObserver observer : new ArrayList<>(observers)) {
        observer.onTasksChanged(snapshot, eventMessage);
    }
}
```

**Where it sits in MVC:** Subject and Observer contracts sit in `com.todolist.model.observer`, Concrete Subject in `TaskModel`, Concrete Observers in `com.todolist.view`, and explicit subscription wiring in `Main.java`.

---

### 3.5 Summary of Pattern Choices and MVC Placement

| Category | Chosen Pattern | Rejected Alternative | MVC Layer |
| :--- | :--- | :--- | :--- |
| **Creational** | Builder (`Task.Builder`) | Long constructor with nulls / mutable setters | Model (`com.todolist.model`) |
| **Structural** | Adapter (`Csv` & `Json` adapters) | Manual CSV strings / direct library calls | Model boundary (`model.export`) |
| **Behavioral #1** | Command (`Command` + `CommandHistory`) | Full list snapshots / controller `switch` undo | Controller (Receiver: Model) |
| **Behavioral #2** | Observer (`TaskSubject` + `TaskObserver`) | Manual `refreshView()` in every handler / Model importing View | Model contract → View observers |

---

## 4. UML Diagrams

Each design pattern and architectural view has its own dedicated diagram so class responsibilities and pattern roles remain easy to inspect:

### 4.1 High-Level MVC Architecture Overview (`UML_MVC_Architecture.png`)
Three vertical swimlanes (`VIEW LAYER`, `CONTROLLER LAYER`, `MODEL LAYER`) illustrate overall dependencies, showing zero outgoing imports from Model and closing the classic MVC loop through `TaskObserver`.

### 4.2 Creational Pattern — Builder Class Diagram (`UML_Class_Builder.png`)
Models `TaskController` and `TaskStorage` as clients calling `Task.Builder` to construct immutable `Task` products referencing `Priority`, with centralized validation in `build()`.

### 4.3 Structural Pattern — Adapter Class Diagram (`UML_Class_Adapter.png`)
Models `TaskModel` depending solely on the `TaskExporter` target interface, while `CsvTaskExportAdapter` and `JsonTaskExportAdapter` adapt `CSVPrinter`/`CSVFormat` (Apache Commons CSV) and `Gson` (Google Gson).

### 4.4 Behavioral Pattern — Command Class Diagram (`UML_Class_Command.png`)
Models `TaskController` (Client) invoking `CommandHistory` (Invoker with `undoStack` and `redoStack`), `Command` interface, the four concrete commands holding minimal state, and `TaskModel` (Receiver).

### 4.5 Behavioral Pattern — Observer Class Diagram (`UML_Class_Observer.png`)
Models `TaskSubject` and `TaskObserver` inside the Model package, `TaskModel` as Concrete Subject notifying `0..*` observers, and `TaskConsoleView` + `TaskStatsObserver` as Concrete Observers in the View layer.

### 4.6 Dynamic Sequence Diagram — Command & Observer (`UML_Sequence_Diagram.png`)
Traces 24 numbered messages across seven lifelines (`User`, `View`, `Controller`, `History`, `cmd: AddTaskCmd`, `Model`, `Stats`):
- **Phase 1 — Execute + Observer Broadcast (`1–13`):** User enters fields (`1–2`); Controller builds `draftTask` via `Task.Builder` (`3`), creates `AddTaskCommand` (`4`), and invokes `CommandHistory.executeCommand` (`5`); History runs `cmd.execute()` (`6`), calling `model.addTask` (`7`); Model self-calls `notifyObservers` (`8`), broadcasting automatically to `View.onTasksChanged` (`9` → `10` renders list) and `Stats.onTasksChanged` (`11`), returns `addedTask` (`12`), and History pushes `cmd` onto `undoStack` (`13`).
- **Phase 2 — Undo + Observer Broadcast (`14–24`):** User selects Undo (`14–15`); Controller calls `history.undo()` (`16`); History pops and runs `cmd.undo()` (`17`), deleting the task by ID in `TaskModel` (`18`); Model self-calls `notifyObservers` (`19`), triggering `View.onTasksChanged` (`20–21`) and `Stats.onTasksChanged` (`22`), returns `Optional<Task>` (`23`), and History pushes `cmd` onto `redoStack` (`24`).

---

## 5. Software Design Principles

- **Open/Closed Principle (OCP):** Adding new export formats requires only implementing `TaskExporter`; adding new undoable operations requires only implementing `Command`; adding new reactive UI panels requires only registering another `TaskObserver`.
- **Single Responsibility Principle (SRP):** `Task.Builder` handles validation, `TaskStorage` handles persistence, `TaskModel` owns business rules and notifications, `CommandHistory` manages undo/redo stacks, and `TaskConsoleView` / `TaskStatsObserver` handle presentation.
- **Dependency Inversion & Testability:** `TaskController` depends on `TaskView`, `TaskModel` depends on `TaskExporter` and `TaskObserver` abstractions, and constructor injection (`TaskModel(TaskStorage)`, `TaskController(TaskModel, TaskView, CommandHistory)`) enables isolated unit testing without disk or console side effects.

---

## 6. Build, Execution, and Test Verification

All 21 automated tests across 5 JUnit 5 suites passed (`test.bat`, 674 ms):

| Test Suite | Result | Verified Behavior |
| :--- | :---: | :--- |
| `TaskBuilderTest` | 5 / 5 | Title defaults, optional fields, validation errors, immutable tags, `Builder.from()` |
| `CommandHistoryTest` | 6 / 6 | Add/Edit/Toggle/Delete execute-undo-redo, index & ID restoration, redo stack clearing, failed command safety |
| `TaskExporterAdapterTest` | 3 / 3 | Commons CSV RFC 4180 escaping of commas and quotes, Gson JSON formatting, adapter swapping, file output |
| `TaskObserverTest` | 5 / 5 | Multi-observer broadcasts on mutations, automatic Undo/Redo notifications, unsubscribe, duplicate guard, failed mutation safety |
| `MvcArchitectureTest` | 2 / 2 | Zero View/Controller imports or console prints in Model; Controller depends on `TaskView` interface only |
| **Total** | **21 / 21** | **0 failed, 0 skipped** |

Verified live CLI Observer auto-broadcast & Apache Commons CSV RFC 4180 output during smoke testing:

```text
[OBSERVER -> VIEW] Model updated: Task #4 added: "Smoke "Observer" Test, live"
[OBSERVER -> STATS] Total: 4 | Completed: 0 | Pending: 4 | High Priority: 3
...
4,"Smoke ""Observer"" Test, live",Verify MVC notifications,HIGH,2026-12-10,Testing,observer; mvc,PENDING
```

---

## 7. Conclusion

The To-Do List application implements strict MVC separation across `model`, `view`, and `controller` packages and applies four GoF patterns—Builder, Adapter, Command, and Observer—to real architectural needs: validated immutable task construction, external CSV/JSON library adaptation, reversible command history, and automatic MVC Model-to-View synchronization, backed by 21 passing automated tests and dedicated UML diagrams per pattern.
