package com.todolist;

import com.todolist.controller.TaskController;
import com.todolist.controller.TaskGuiController;
import com.todolist.controller.command.CommandHistory;
import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.TaskModel;
import com.todolist.model.observer.AuditFileLoggerObserver;
import com.todolist.model.storage.TaskStorage;
import com.todolist.view.TaskConsoleView;
import com.todolist.view.TaskStatsObserver;
import com.todolist.view.swing.ActivityAlertsFrame;
import com.todolist.view.swing.LiveStatsDashboardFrame;
import com.todolist.view.swing.TaskManagerFrame;
import java.nio.file.Path;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point wiring Model, View, and Controller explicitly via constructor injection.
 *
 * <p>Implements strict MVC with four GoF patterns:
 * <ol>
 *   <li>Creational: Builder ({@link Task.Builder})</li>
 *   <li>Structural: Adapter ({@link com.todolist.model.export.CsvTaskExportAdapter} and
 *       {@link com.todolist.model.export.JsonTaskExportAdapter})</li>
 *   <li>Behavioral: Command ({@link com.todolist.controller.command.Command} and
 *       {@link CommandHistory})</li>
 *   <li>Behavioral: Observer ({@link com.todolist.model.observer.TaskSubject},
 *       {@link com.todolist.model.observer.TaskObserver},
 *       {@link com.todolist.model.observer.TaskEvent},
 *       {@link AuditFileLoggerObserver}, {@link TaskManagerFrame},
 *       {@link LiveStatsDashboardFrame}, and {@link ActivityAlertsFrame})</li>
 * </ol></p>
 *
 * <p>Launches the multi-window Swing GUI by default; pass {@code --cli} to run in console mode.</p>
 */
public class Main {

    public static void main(String[] args) {
        TaskStorage storage = new TaskStorage(Path.of("tasks_data.json"));
        TaskModel model = new TaskModel(storage);

        if (model.getAllTasks().isEmpty()) {
            preloadSampleTasks(model);
        }

        // Persistent disk audit observer (Observer #4)
        AuditFileLoggerObserver auditLogger = new AuditFileLoggerObserver(Path.of("task_audit.log"));
        model.addObserver(auditLogger);

        boolean cliMode = args.length > 0 && "--cli".equalsIgnoreCase(args[0]);
        if (cliMode) {
            launchCli(model);
        } else {
            launchMultiWindowSwing(model);
        }
    }

    private static void launchMultiWindowSwing(TaskModel model) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing look and feel
            }

            CommandHistory history = new CommandHistory();
            TaskGuiController guiController = new TaskGuiController(model, history);
            List<Task> initialSnapshot = model.getAllTasks();

            // Three independent Swing windows all observing the same TaskModel Subject
            TaskManagerFrame mainFrame = new TaskManagerFrame(guiController);
            LiveStatsDashboardFrame statsFrame = new LiveStatsDashboardFrame(initialSnapshot);
            ActivityAlertsFrame alertsFrame = new ActivityAlertsFrame(initialSnapshot);

            model.addObserver(mainFrame);
            model.addObserver(statsFrame);
            model.addObserver(alertsFrame);

            // Position windows side-by-side so live Observer updates are immediately visible
            mainFrame.setLocation(60, 80);
            statsFrame.setLocation(835, 80);
            alertsFrame.setLocation(835, 395);

            mainFrame.setVisible(true);
            statsFrame.setVisible(true);
            alertsFrame.setVisible(true);
        });
    }

    private static void launchCli(TaskModel model) {
        TaskConsoleView view = new TaskConsoleView();
        TaskStatsObserver statsObserver = new TaskStatsObserver();
        model.addObserver(view);
        model.addObserver(statsObserver);

        CommandHistory history = new CommandHistory();
        TaskController controller = new TaskController(model, view, history);
        controller.start();
    }

    private static void preloadSampleTasks(TaskModel model) {
        model.addTask(new Task.Builder("Review GoF Design Patterns slides")
                .description("Study Builder, Adapter, Command, and Observer patterns with UML notation")
                .priority(Priority.HIGH)
                .dueDate("2026-11-30")
                .category("University")
                .tags(List.of("mcldp", "slides"))
                .build());

        model.addTask(new Task.Builder("Prepare Lab 01 UML diagrams")
                .description("Draw MVC swimlane class diagram and Command execute/undo sequence")
                .priority(Priority.HIGH)
                .dueDate("2026-12-02")
                .category("University")
                .tags(List.of("uml", "lab01"))
                .build());

        model.addTask(new Task.Builder("Verify CSV and JSON exports")
                .description("Test quoting, escaping, and file output on sample tasks")
                .priority(Priority.MEDIUM)
                .dueDate("2026-12-05")
                .category("Project")
                .tags(List.of("testing"))
                .build());
    }
}
