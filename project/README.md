# MCLDP Lab 01 — To-Do List (MVC + Builder, Adapter, Command, Observer)

A To-Do List application written in **Java 21** structured according to the **Model-View-Controller (MVC)** architectural pattern and implementing four GoF design patterns across all three categories:

1. **Creational — Builder (`Task.Builder`)**: Fluent, validated construction of immutable `Task` entities (`title`, `description`, `priority`, `dueDate`, `category`, `tags`, `completed`) in the **Model** layer.
2. **Structural — Adapter (`CsvTaskExportAdapter`, `JsonTaskExportAdapter`)**: Adapts **Apache Commons CSV** (`CSVPrinter`) and **Google Gson** (`Gson`) to the domain `TaskExporter` interface at the **Model** boundary.
3. **Behavioral — Command (`Command`, `CommandHistory`, `AddTaskCommand`, `EditTaskCommand`, `ToggleTaskStatusCommand`, `DeleteTaskCommand`)**: Encapsulates reversible task actions with **Undo / Redo** stacks and action history in the **Controller** layer.
4. **Behavioral — Observer (`TaskSubject`, `TaskObserver`, `TaskConsoleView`, `TaskStatsObserver`)**: Implements classic MVC synchronization where `TaskModel` notifies subscribed observers automatically on every state mutation and undo/redo without depending on View or Controller classes.

---

## Project Layout

```text
real mcldp project/
├── project/
│   ├── pom.xml                                  # Maven build configuration (Java 21)
│   ├── README.md                                # Build, run, and test instructions
│   ├── compile.bat / run.bat / test.bat         # Windows helper scripts (uses lib/*.jar)
│   ├── lib/
│   │   ├── commons-csv-1.10.0.jar               # Apache Commons CSV (Adaptee #1)
│   │   ├── gson-2.11.0.jar                      # Google Gson (Adaptee #2 & JSON storage)
│   │   └── junit-platform-console-standalone-1.11.0.jar
│   └── src/
│       ├── main/java/com/todolist/
│       │   ├── Main.java                        # Entry point (explicit constructor & observer wiring)
│       │   ├── model/
│       │   │   ├── Priority.java                # Priority enum (LOW, MEDIUM, HIGH)
│       │   │   ├── Task.java                    # Immutable Task entity + nested Task.Builder
│       │   │   ├── TaskModel.java               # Core Model (Command Receiver + Observer ConcreteSubject)
│       │   │   ├── observer/
│       │   │   │   ├── TaskSubject.java         # Observer Subject interface
│       │   │   │   └── TaskObserver.java        # Observer subscriber interface (0 UI coupling)
│       │   │   ├── storage/TaskStorage.java     # In-memory or JSON file storage (no Singleton)
│       │   │   └── export/
│       │   │       ├── TaskExporter.java        # Adapter Target interface
│       │   │       ├── CsvTaskExportAdapter.java
│       │   │       └── JsonTaskExportAdapter.java
│       │   ├── view/
│       │   │   ├── TaskView.java                # View abstraction interface
│       │   │   ├── TaskConsoleView.java         # Terminal View + Concrete Observer #1
│       │   │   └── TaskStatsObserver.java       # Live Task Stats + Concrete Observer #2
│       │   └── controller/
│       │       ├── TaskController.java          # MVC Controller (depends on TaskView interface)
│       │       └── command/
│       │           ├── Command.java             # Command interface
│       │           ├── CommandHistory.java      # Invoker (undoStack + redoStack)
│       │           ├── AddTaskCommand.java
│       │           ├── EditTaskCommand.java
│       │           ├── ToggleTaskStatusCommand.java
│       │           └── DeleteTaskCommand.java
│       └── test/java/com/todolist/
│           ├── MvcArchitectureTest.java         # Verifies strict MVC package isolation
│           ├── model/TaskBuilderTest.java       # Builder defaults, validation, immutability
│           ├── model/observer/TaskObserverTest.java # Subject/Observer broadcasts, undo/redo sync, unsubscribe
│           ├── model/export/TaskExporterAdapterTest.java  # CSV escaping, JSON export, file I/O
│           └── controller/command/CommandHistoryTest.java # Execute, undo, redo, stack clearing
├── report/
│   ├── UML_MVC_Architecture.png                 # High-level MVC overview diagram
│   ├── UML_Class_Builder.png                    # Dedicated Builder pattern class diagram
│   ├── UML_Class_Adapter.png                    # Dedicated Adapter pattern class diagram
│   ├── UML_Class_Command.png                    # Dedicated Command pattern class diagram
│   ├── UML_Class_Observer.png                   # Dedicated Observer pattern class diagram
│   ├── UML_Sequence_Diagram.png                 # Execute + Undo + Observer runtime sequence
│   └── REPORT.md / Report_Lab01_MCLDP.docx / Report_Lab01_MCLDP.pdf
└── study-and-defense/
    ├── Project_Layout_And_Diagrams.pdf
    └── Complete_Guide_And_Code_Walkthrough.docx / Complete_Guide_And_Code_Walkthrough.pdf
```

---

## Prerequisites

- **Java Development Kit (JDK) 21+** (`javac` and `java`)
- Optional: **Apache Maven 3.9+** (if building via `pom.xml`), or run directly using the included JARs in `lib/`.

---

## How to Build, Run, and Test

### Option 1: Using Apache Maven (Windows / macOS / Linux)

```bash
# Run all 21 JUnit 5 automated tests
mvn test

# Run the interactive CLI application
mvn compile exec:java
```

### Option 2: Using Standard `javac` / `java` (Without Maven)

**Linux / macOS:**
```bash
mkdir -p target/classes target/test-classes
find src/main/java -name "*.java" > main_sources.txt
javac -encoding UTF-8 -d target/classes -cp "lib/commons-csv-1.10.0.jar:lib/gson-2.11.0.jar" @main_sources.txt

find src/test/java -name "*.java" > test_sources.txt
javac -encoding UTF-8 -d target/test-classes -cp "target/classes:lib/*" @test_sources.txt

# Run tests
java -jar lib/junit-platform-console-standalone-1.11.0.jar execute --class-path "target/classes:target/test-classes:lib/commons-csv-1.10.0.jar:lib/gson-2.11.0.jar" --scan-class-path

# Run application
java -cp "target/classes:lib/commons-csv-1.10.0.jar:lib/gson-2.11.0.jar" com.todolist.Main
```

**Windows (Command Prompt / PowerShell):**
```bat
compile.bat
test.bat
run.bat
```

---

## Automated Test Suite Results

Executed via JUnit Platform Console Launcher 1.11.0:

| Test Class | Tests Passed | What It Verifies |
| :--- | :---: | :--- |
| `TaskBuilderTest` | 5 / 5 | Required title, defaults, optional fields, validation exceptions, tag immutability, `Builder.from()` copy |
| `CommandHistoryTest` | 6 / 6 | Add/Edit/Toggle/Delete execute, undo (exact index/ID restoration), redo, clearing redo stack, failed command safety |
| `TaskExporterAdapterTest` | 3 / 3 | Apache Commons CSV escaping of commas/quotes, Gson JSON output, adapter swapping, UTF-8 file export |
| `TaskObserverTest` | 5 / 5 | Multi-observer broadcasts on add/edit/toggle/delete, automatic Undo/Redo notifications, unsubscribe, duplicate guard, failed mutation safety |
| `MvcArchitectureTest` | 2 / 2 | Zero View/Controller imports or console prints in Model; Controller uses `TaskView` interface only |
| **Total** | **21 / 21** | **All tests passed (0 skipped, 0 failed)** |
