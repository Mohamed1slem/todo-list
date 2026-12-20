# MCLDP Lab 01 — To-Do List Management System (MVC + 4 GoF Design Patterns)

[![Java 21 CI](https://github.com/Mohamed1slem/todo-list/actions/workflows/ci.yml/badge.svg)](https://github.com/Mohamed1slem/todo-list/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![JUnit 5](https://img.shields.io/badge/JUnit%205-24%2F24%20Passing-25A162)
![Architecture](https://img.shields.io/badge/Architecture-Strict%20MVC-1E3A5F)

**Authors:** Khimkhem Mohamed Islem & Mechiakh Mohamed Ouassim | **Group:** Group 2 | **Program:** Master 1 Software Engineering (Abdelhamid Mehri University — Constantine 2)

An interactive **Java 21** multi-window **Swing** To-Do List Management Application (with optional `--cli` mode) built following strict **Model-View-Controller (MVC)** separation and applying four **Gang of Four (GoF)** design patterns across all three categories:

1. **Creational — Builder (`Task.Builder`)**: Fluent construction of immutable `Task` objects with default values and centralized validation inside `build()`.
2. **Structural — Adapter (`CsvTaskExportAdapter`, `JsonTaskExportAdapter`)**: Adapts **Apache Commons CSV** (`CSVPrinter`) and **Google Gson** (`Gson`) behind the domain `TaskExporter` interface at the Model boundary.
3. **Behavioral — Command (`Command`, `CommandHistory`, `AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand`)**: Encapsulates reversible task mutations with multi-step **Undo / Redo** stacks and exact index/ID restoration.
4. **Behavioral — Observer (`TaskSubject`, `TaskObserver`, `TaskEvent`, `AuditFileLoggerObserver`, `TaskManagerFrame`, `LiveStatsDashboardFrame`, `ActivityAlertsFrame`)**: `TaskModel` (Concrete Subject) broadcasts immutable `TaskEvent` payloads to three independent Swing windows on the EDT and a persistent disk audit logger (`task_audit.log`) without importing any View or Controller classes.

---

## Repository Structure

```text
.
├── README.md                          # Repository overview & quick-start guide
├── .gitignore
├── project/                           # Java 21 Maven project & helper scripts
│   ├── pom.xml
│   ├── README.md
│   ├── compile.bat / run.bat / test.bat
│   ├── lib/                           # Apache Commons CSV 1.10, Gson 2.11, JUnit 5.11
│   └── src/
│       ├── main/java/com/todolist/
│       │   ├── Main.java
│       │   ├── model/                 # Task, Task.Builder, Priority, TaskModel, storage/, export/, observer/
│       │   ├── view/                  # TaskView, TaskConsoleView, TaskStatsObserver
│       │   └── controller/            # TaskController, command/
│       └── test/java/com/todolist/    # 5 JUnit 5 test suites (24 tests)
└── report/                            # Lab report & per-pattern UML diagrams
    ├── REPORT.md
    ├── Report_Lab01_MCLDP.docx
    ├── Report_Lab01_MCLDP.pdf
    ├── UML_MVC_Architecture.png
    ├── UML_Class_Builder.png
    ├── UML_Class_Adapter.png
    ├── UML_Class_Command.png
    ├── UML_Class_Observer.png
    └── UML_Sequence_Diagram.png
```

---

## Quick Start (Build, Test, and Run)

All commands run from the `project/` directory (requires **JDK 21+**):

```bash
cd project
```

### Option A — Windows Helper Scripts (No Maven Required)
```bat
test.bat
run.bat
```

### Option B — Apache Maven
```bash
mvn test
mvn compile exec:java
```

*(See [project/README.md](project/README.md) for standalone `javac`/`java` commands on Linux and macOS.)*

---

## Automated Test Results (24 / 24 Passing)

| Test Suite | Result | What It Verifies |
| :--- | :---: | :--- |
| `TaskBuilderTest` | 5 / 5 | Required title, defaults, optional fields, validation exceptions, immutable tags, `Builder.from()` |
| `CommandHistoryTest` | 7 / 7 | Add/Edit/Toggle/Delete execute, undo (exact index/ID preservation), redo, stack clearing, failed command safety, failing-undo stack preservation |
| `TaskExporterAdapterTest` | 3 / 3 | Apache Commons CSV RFC 4180 escaping, Google Gson JSON output, adapter swapping, UTF-8 file export |
| `TaskObserverTest` | 7 / 7 | Typed `TaskEvent` broadcasts, automatic Undo/Redo notifications, persistent `AuditFileLoggerObserver` disk writes, unsubscribe, duplicate guard, failed mutation safety, failing-observer isolation |
| `MvcArchitectureTest` | 2 / 2 | Zero View/Controller imports or console printing in Model; Controller has no `TaskConsoleView` reference or direct console printing |
| **Total** | **24 / 24** | **0 failed, 0 skipped** |

---

## GitHub Engineering Workflow & Utilities (4 Features)

This public repository applies four GitHub engineering utilities to enforce automated verification, structured collaboration, and formal release tracking:

1. **GitHub Actions CI (`.github/workflows/ci.yml`)**: Automatically compiles the project under **Temurin JDK 21** and runs all **24 JUnit 5 + `MvcArchitectureTest`** checks (`mvn -B test`) on every push and Pull Request to `main`, surfaced via the live CI badge above.
2. **GitHub Issues & Structured Templates (`.github/ISSUE_TEMPLATE/`)**: Standardized `bug_report.md` and `feature_request.md` templates requiring MVC layer identification and test acceptance criteria (demonstrated via tracked and closed Issues `#1` and `#2`).
3. **Pull Requests & PR Template (`.github/PULL_REQUEST_TEMPLATE.md`)**: Feature-branch review workflow with a mandatory verification checklist (JDK 21 compilation, JUnit 5 pass, strict MVC isolation, documentation sync) and automatic issue closure (demonstrated via merged PR `#3` from `feature/github-ci-and-docs` into `main`).
4. **GitHub Releases (Semantic Versioning)**: Tagged milestone release **`v1.0.0 — Lab 01 Final Submission (MVC + 4 GoF Patterns)`** archiving the verified submission state.

---

## Report & UML Diagrams

- **Written Report (with inline UML Class Diagrams, Code Structure, Source Code & GitHub Workflow):** [report/REPORT.md](report/REPORT.md) | [report/Report_Lab01_MCLDP.docx](report/Report_Lab01_MCLDP.docx) | [report/Report_Lab01_MCLDP.pdf](report/Report_Lab01_MCLDP.pdf)

### High-Level MVC Architecture Overview
![MVC Architecture Overview](report/UML_MVC_Architecture.png)

### Creational Pattern — Builder
![Builder Class Diagram](report/UML_Class_Builder.png)

### Structural Pattern — Adapter
![Adapter Class Diagram](report/UML_Class_Adapter.png)

### Behavioral Pattern — Command
![Command Class Diagram](report/UML_Class_Command.png)

### Behavioral Pattern — Observer
![Observer Class Diagram](report/UML_Class_Observer.png)
