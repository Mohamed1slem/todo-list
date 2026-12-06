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
4. GoF Design Patterns Applied
   - 4.1 Creational Pattern: Builder (`Task.Builder`)
   - 4.2 Structural Pattern: Adapter (`CsvTaskExportAdapter` & `JsonTaskExportAdapter`)
   - 4.3 Behavioral Pattern: Command (`Command` & `CommandHistory`)
   - 4.4 Behavioral Pattern: Observer (`TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver` & 3 Swing Windows)
   - 4.5 Pattern Selection Summary
5. UML Modeling and Behavioral Trace
6. Verification, Build, and Automated Test Results
7. Conclusion
8. Recommendations and Next Steps
9. References (IEEE)
10. Appendix A: Build, Execution, and Project Structure

---

## 1. Executive Summary (Abstract)

This technical report documents the design, implementation, and verification of a Java 21 **To-Do List Management System** structured under strict **Model-View-Controller (MVC)** separation and four Gang of Four (GoF) design patterns: **Builder**, **Adapter**, **Command**, and **Observer** [1]. The primary engineering objective is to demonstrate how each pattern resolves a concrete architectural problem without violating layer boundaries.

The Model layer (`com.todolist.model`) maintains zero dependencies on user interface or controller packages, enforced programmatically through `MvcArchitectureTest`. In particular, the **Observer** pattern broadcasts immutable `TaskEvent` payloads from `TaskModel` (Concrete Subject) to four decoupled subscribers: three independent Java Swing windows (`TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`) updating on the Event Dispatch Thread [3] and a persistent disk audit logger (`AuditFileLoggerObserver` writing to `task_audit.log`).

Automated verification confirms that all **22 JUnit 5 tests across 5 test suites pass** with zero failures or skipped cases. Future iterations should introduce a SQLite persistence adapter, scheduled deadline notifications, and automated headless Swing UI tests.

---

## 2. Introduction

### 2.1 Context
Interactive desktop applications frequently suffer from tight coupling between business state, third-party serialization libraries, undo/redo logic, and multiple synchronized views. When user interface windows directly mutate domain structures or manually refresh sibling windows, maintenance cost rises and automated unit testing becomes impractical.

### 2.2 Objectives
The objectives of Lab 01 are to:
1. Enforce strict MVC separation across `model`, `view`, and `controller` packages with verifiable dependency rules.
2. Apply one Creational (**Builder**), one Structural (**Adapter**), and two Behavioral (**Command** and **Observer**) GoF design patterns to justified architectural problems.
3. Document static and dynamic structures using standard UML 2.5 diagrams and verify correctness through an automated JUnit 5 test suite.

### 2.3 Scope
The system delivers a multi-window Java 21 Swing desktop application (with an optional `--cli` terminal mode) supporting task creation, editing, status toggling, deletion, filtering, multi-step undo/redo, live productivity metrics, real-time event/overdue alerting, persistent disk auditing (`task_audit.log`), JSON storage (`tasks_data.json`), and RFC 4180 CSV / JSON export.

---

## 3. Architectural Design: Strict MVC and Dependency Isolation

Dependencies flow strictly from the View and Controller layers toward the Model layer. Neither the Model nor its sub-packages import classes from `com.todolist.view` or `com.todolist.controller`, and no Model or Controller class writes directly to `System.out` or `System.err`. Table 1 summarizes layer ownership and dependency constraints.

**Table 1.** MVC Layer Distribution, Owned Classes, and Dependency Rules.

| MVC Layer | Packages & Classes | Responsibilities & Dependency Rules |
| :--- | :--- | :--- |
| **Model** | `com.todolist.model`, `.export`, `.observer`, `.storage`: `Task`, `Task.Builder`, `Priority`, `TaskModel`, `TaskStorage`, `TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver`, `TaskExporter`, `CsvTaskExportAdapter`, `JsonTaskExportAdapter` | Owns domain entities, centralized validation, filtering, JSON persistence, export adapters, typed Observer broadcasting, and persistent disk audit logging (`task_audit.log`). Zero imports from View or Controller. |
| **View** | `com.todolist.view`, `com.todolist.view.swing`: `TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`, `TaskView`, `TaskConsoleView`, `TaskStatsObserver` | Renders three independent Swing GUI windows (plus optional `--cli` console UI). Implements `TaskObserver` to refresh on the Swing Event Dispatch Thread upon `TaskEvent` broadcasts. |
| **Controller** | `com.todolist.controller`, `.command`: `TaskGuiController`, `TaskController`, `Command`, `CommandHistory`, `AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand` | Translates user actions into validated `Task.Builder` instances, executes reversible commands via `CommandHistory`, and selects export adapters. Never manually refreshes sibling windows. |

---

## 4. GoF Design Patterns Applied

### 4.1 Creational Pattern: Builder (`Task.Builder`)
**Location:** Model layer (`com.todolist.model.Task.Builder`).

**Problem Solved:** A `Task` entity contains one mandatory field (`title`) and seven optional or defaulted fields (`id`, `description`, `priority`, `dueDate`, `category`, `tags`, `completed`). Validation invariants—rejecting blank titles, titles exceeding 200 characters, invalid ISO-8601 dates, negative identifiers, or blank tags—must execute in one centralized boundary before any instance exists.

**Rejected Alternative:** Telescoping constructors reduce readability and invite positional argument errors; public mutable setters allow partially initialized objects and compromise Undo/Redo snapshot integrity.

**Implementation:** `Task` is immutable (`private final` fields, unmodifiable tag list, private constructor). `Task.Builder` provides a fluent API plus `Builder.from(Task)` for safe edited copies and validates all invariants in `build()`.

### 4.2 Structural Pattern: Adapter (`CsvTaskExportAdapter` & `JsonTaskExportAdapter`)
**Location:** Model boundary (`com.todolist.model.export`).

**Problem Solved:** Third-party libraries—Apache Commons CSV (`CSVPrinter`, `CSVFormat`) [4] and Google Gson (`Gson`) [5]—expose incompatible APIs that have no awareness of `Task` or Java 21 `LocalDate` formatting.

**Rejected Alternative:** Hand-written CSV string concatenation mixes formatting into `TaskModel` and breaks on embedded commas or double quotes; calling third-party APIs inside the Controller tightly couples control logic to external vendors.

**Implementation:** Both adapters implement the domain `TaskExporter` interface (`export(List<Task>)`, `getFormatName()`, `getFileExtension()`), translating immutable `Task` lists into RFC 4180 CSV or pretty-printed JSON.

### 4.3 Behavioral Pattern: Command (`Command` & `CommandHistory`)
**Location:** Controller layer (`com.todolist.controller.command`), with `TaskModel` acting as Receiver.

**Problem Solved:** Users require reliable multi-step Undo and Redo across additions, edits, status toggles, and deletions, including restoring deleted tasks at their exact prior index.

**Rejected Alternative:** Deep-cloning the entire task list on every edit wastes memory; a monolithic `switch` statement in the Controller scatters reversal logic and violates the Open/Closed Principle [2].

**Implementation:** `Command` declares `execute()`, `undo()`, and `getDescription()`. Four concrete commands (`AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand`) store minimal reversal state, while `CommandHistory` manages `undoStack` and `redoStack`.

### 4.4 Behavioral Pattern: Observer (`TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver` & 3 Swing Windows)
**Location:** Contracts and persistent logger in `com.todolist.model.observer`; Concrete Subject in `TaskModel`; three GUI Concrete Observers in `com.todolist.view.swing`.

**Problem Solved:** Whenever any mutation or Undo/Redo alters `TaskModel`, four independent subsystems must react immediately: (1) `TaskManagerFrame` refreshes the main task table and Undo/Redo button states; (2) `LiveStatsDashboardFrame` recalculates Total, Completed, Pending, High-Priority, Overdue KPIs, completion percentage, and category counts; (3) `ActivityAlertsFrame` streams the live event feed and updates overdue/high-priority alert banners; and (4) `AuditFileLoggerObserver` appends a timestamped line to `task_audit.log` on disk. Under strict MVC, `TaskModel` must not import any Swing window or controller.

**Rejected Alternatives:**
- *Manual cross-window refresh calls in the Controller:* Introduces severe tight coupling between independent windows and mixes disk auditing into UI control logic.
- *Periodic timer polling from each Swing window:* Wastes CPU cycles, introduces visible latency, and fails to capture transient events (such as Undo/Redo) reliably for persistent auditing.

**Implementation:** `TaskModel` implements `TaskSubject` and broadcasts immutable `TaskEvent` payloads (`ADDED`, `UPDATED`, `DELETED`, `RESTORED`) via `notifyObservers(TaskEvent)`. All three Swing windows safely dispatch UI updates via `SwingUtilities.invokeLater(...)` [3], while `AuditFileLoggerObserver` writes directly to `task_audit.log`.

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

## 5. UML Modeling and Behavioral Trace

Six dedicated UML 2.5 diagrams document the static architecture and dynamic runtime flow:

- **Figure 1 (`UML_MVC_Architecture.png`):** High-level MVC architecture swimlanes verifying zero outgoing dependencies from Model to View or Controller.
- **Figure 2 (`UML_Class_Builder.png`):** Builder class diagram depicting `Task.Builder` validation and immutable `Task` construction.
- **Figure 3 (`UML_Class_Adapter.png`):** Adapter class diagram decoupling `TaskModel` from Apache Commons CSV and Google Gson via `TaskExporter`.
- **Figure 4 (`UML_Class_Command.png`):** Command class diagram modeling `CommandHistory` (`undoStack`, `redoStack`), `Command`, four concrete commands, and `TaskModel` as Receiver.
- **Figure 5 (`UML_Class_Observer.png` / `UML_Class_Observer.svg`):** UML 2.5 Observer class diagram modeling `TaskSubject`, `TaskObserver`, `TaskModel` (Concrete Subject), `TaskEvent` (`<<creates>>`), `AuditFileLoggerObserver`, and the three Swing windows (`TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`) implementing `TaskObserver`.
- **Figure 6 (`UML_Sequence_Diagram.png`):** Dynamic sequence diagram tracing Command execution, Undo, and automatic Observer broadcast across lifelines.

---

## 6. Verification, Build, and Automated Test Results

The project compiles under JDK 21 (`compile.bat` / Maven) and is verified by 22 automated JUnit 5 tests [6] executed via `test.bat`. Table 3 reports the test suite breakdown.

**Table 3.** Automated JUnit 5 Test Suite Results (`test.bat`, JDK 21).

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

The To-Do List Management System satisfies every objective of Lab 01. Strict MVC dependency isolation is enforced and automatically verified by `MvcArchitectureTest`, and all four GoF patterns—Builder, Adapter, Command, and Observer—address genuine architectural requirements. Upgrading the Observer implementation to broadcast typed `TaskEvent` objects from `TaskModel` to three independent Swing windows and a persistent disk audit logger provides a clear, real-world demonstration of decoupled one-to-many event propagation, backed by 22 passing automated tests.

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
- **Run Automated Tests:** `project\test.bat` (executes all 22 JUnit 5 tests via `junit-platform-console-standalone-1.11.0.jar`)
- **Launch Multi-Window Swing GUI:** `project\run.bat` (opens `TaskManagerFrame`, `LiveStatsDashboardFrame`, and `ActivityAlertsFrame` side-by-side and logs events to `task_audit.log`)
- **Launch Optional Console Mode:** `java -cp "target\classes;lib\commons-csv-1.10.0.jar;lib\gson-2.11.0.jar" com.todolist.Main --cli`
