package com.todolist.view.swing;

import com.todolist.controller.TaskGuiController;
import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.observer.TaskEvent;
import com.todolist.model.observer.TaskObserver;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * <b>Behavioral Pattern (Observer): Concrete Observer #1 (Main Task Manager Window).</b>
 *
 * <p>Primary Swing window allowing users to add, edit, toggle, delete, filter, undo/redo,
 * and export tasks via {@link TaskGuiController}. Implements {@link TaskObserver} so its
 * task table and Undo/Redo button states refresh automatically on the Swing EDT whenever
 * {@link com.todolist.model.TaskModel} broadcasts a {@link TaskEvent}.</p>
 */
public class TaskManagerFrame extends JFrame implements TaskObserver {

    private static final String[] COLUMNS = {
        "ID", "Status", "Title", "Priority", "Due Date", "Category", "Tags"
    };

    private final TaskGuiController controller;
    private final DefaultTableModel tableModel;
    private final JTable taskTable;
    private final JComboBox<String> filterBox;
    private final JButton undoButton;
    private final JButton redoButton;
    private final JLabel statusBar;

    public TaskManagerFrame(TaskGuiController controller) {
        super("Task Manager — Observer #1 (Main View)");
        this.controller = controller;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(760, 560);
        setMinimumSize(new Dimension(680, 440));
        setLayout(new BorderLayout(10, 10));

        // Header panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(27, 54, 93));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel titleLabel = new JLabel("To-Do List Manager (MVC + Observer)");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 17));

        JLabel subLabel = new JLabel("Subject: TaskModel  |  Subscriber #1: TaskManagerFrame");
        subLabel.setForeground(new Color(200, 218, 240));
        subLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JPanel titleBox = new JPanel(new BorderLayout(0, 2));
        titleBox.setOpaque(false);
        titleBox.add(titleLabel, BorderLayout.NORTH);
        titleBox.add(subLabel, BorderLayout.SOUTH);
        headerPanel.add(titleBox, BorderLayout.WEST);

        // Filter selector
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filterPanel.setOpaque(false);
        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setForeground(Color.WHITE);
        filterBox = new JComboBox<>(new String[]{
            "All Tasks", "Pending Only", "Completed Only", "High Priority"
        });
        filterBox.addActionListener(e -> reloadTableFromFilter());
        filterPanel.add(filterLabel);
        filterPanel.add(filterBox);
        headerPanel.add(filterPanel, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);

        // Table
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        taskTable = new JTable(tableModel);
        taskTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        taskTable.setRowHeight(26);
        taskTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        taskTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
        taskTable.getColumnModel().getColumn(0).setPreferredWidth(40);
        taskTable.getColumnModel().getColumn(1).setPreferredWidth(95);
        taskTable.getColumnModel().getColumn(2).setPreferredWidth(230);
        taskTable.getColumnModel().getColumn(3).setPreferredWidth(75);
        taskTable.getColumnModel().getColumn(4).setPreferredWidth(90);
        taskTable.getColumnModel().getColumn(5).setPreferredWidth(90);
        taskTable.getColumnModel().getColumn(6).setPreferredWidth(120);

        JScrollPane scrollPane = new JScrollPane(taskTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        add(scrollPane, BorderLayout.CENTER);

        // Bottom toolbar + status bar
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 6));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(4, 12, 10, 12));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton addButton = new JButton("+ Add");
        JButton editButton = new JButton("Edit");
        JButton toggleButton = new JButton("Toggle Done");
        JButton deleteButton = new JButton("Delete");
        undoButton = new JButton("Undo");
        redoButton = new JButton("Redo");
        JButton exportCsvButton = new JButton("Export CSV");
        JButton exportJsonButton = new JButton("Export JSON");

        addButton.addActionListener(e -> openAddDialog());
        editButton.addActionListener(e -> openEditDialog());
        toggleButton.addActionListener(e -> handleToggle());
        deleteButton.addActionListener(e -> handleDelete());
        undoButton.addActionListener(e -> handleUndo());
        redoButton.addActionListener(e -> handleRedo());
        exportCsvButton.addActionListener(e -> handleExport(true));
        exportJsonButton.addActionListener(e -> handleExport(false));

        buttonRow.add(addButton);
        buttonRow.add(editButton);
        buttonRow.add(toggleButton);
        buttonRow.add(deleteButton);
        buttonRow.add(undoButton);
        buttonRow.add(redoButton);
        buttonRow.add(exportCsvButton);
        buttonRow.add(exportJsonButton);

        statusBar = new JLabel("Ready  |  Storage: " + controller.getStorageDescription());
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusBar.setForeground(new Color(80, 90, 105));
        statusBar.setBorder(BorderFactory.createEmptyBorder(2, 4, 0, 4));

        bottomPanel.add(buttonRow, BorderLayout.NORTH);
        bottomPanel.add(statusBar, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);

        renderTasks(controller.getAllTasks());
        updateHistoryButtons();
    }

    @Override
    public void onTasksChanged(TaskEvent event) {
        Runnable updateUi = () -> {
            reloadTableFromFilter();
            updateHistoryButtons();
            statusBar.setText("Last event [" + event.getType() + "]: " + event.getMessage());
        };
        if (SwingUtilities.isEventDispatchThread()) {
            updateUi.run();
        } else {
            SwingUtilities.invokeLater(updateUi);
        }
    }

    private void reloadTableFromFilter() {
        String selected = (String) filterBox.getSelectedItem();
        List<Task> tasks;
        if ("Pending Only".equals(selected)) {
            tasks = controller.filterByStatus(false);
        } else if ("Completed Only".equals(selected)) {
            tasks = controller.filterByStatus(true);
        } else if ("High Priority".equals(selected)) {
            tasks = controller.filterByPriority(Priority.HIGH);
        } else {
            tasks = controller.getAllTasks();
        }
        renderTasks(tasks);
    }

    private void renderTasks(List<Task> tasks) {
        tableModel.setRowCount(0);
        for (Task task : tasks) {
            tableModel.addRow(new Object[]{
                task.getId(),
                task.isCompleted() ? "COMPLETED" : "PENDING",
                task.getTitle(),
                task.getPriority().name(),
                task.getDueDate() != null ? task.getDueDate().toString() : "-",
                task.getCategory(),
                task.getTags().isEmpty() ? "-" : String.join(", ", task.getTags())
            });
        }
    }

    private void updateHistoryButtons() {
        undoButton.setEnabled(controller.canUndo());
        redoButton.setEnabled(controller.canRedo());
    }

    private Integer getSelectedTaskId() {
        int row = taskTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a task row first.", "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return (Integer) tableModel.getValueAt(row, 0);
    }

    private void openAddDialog() {
        JTextField titleField = new JTextField(22);
        JTextField descField = new JTextField(22);
        JComboBox<Priority> prioBox = new JComboBox<>(Priority.values());
        prioBox.setSelectedItem(Priority.MEDIUM);
        JTextField dueField = new JTextField(22);
        JTextField catField = new JTextField("General", 22);
        JTextField tagsField = new JTextField(22);

        JPanel form = buildTaskForm(titleField, descField, prioBox, dueField, catField, tagsField);
        int result = JOptionPane.showConfirmDialog(this, form, "Add New Task (Task.Builder)",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                controller.addTask(
                        titleField.getText(),
                        descField.getText(),
                        (Priority) prioBox.getSelectedItem(),
                        dueField.getText(),
                        catField.getText(),
                        tagsField.getText());
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void openEditDialog() {
        Integer id = getSelectedTaskId();
        if (id == null) {
            return;
        }
        Optional<Task> existingOpt = controller.findTaskById(id);
        if (existingOpt.isEmpty()) {
            return;
        }
        Task existing = existingOpt.get();

        JTextField titleField = new JTextField(existing.getTitle(), 22);
        JTextField descField = new JTextField(existing.getDescription(), 22);
        JComboBox<Priority> prioBox = new JComboBox<>(Priority.values());
        prioBox.setSelectedItem(existing.getPriority());
        JTextField dueField = new JTextField(
                existing.getDueDate() != null ? existing.getDueDate().toString() : "", 22);
        JTextField catField = new JTextField(existing.getCategory(), 22);
        JTextField tagsField = new JTextField(String.join(", ", existing.getTags()), 22);

        JPanel form = buildTaskForm(titleField, descField, prioBox, dueField, catField, tagsField);
        int result = JOptionPane.showConfirmDialog(this, form, "Edit Task #" + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                controller.editTask(
                        id,
                        titleField.getText(),
                        descField.getText(),
                        (Priority) prioBox.getSelectedItem(),
                        dueField.getText(),
                        catField.getText(),
                        tagsField.getText());
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleToggle() {
        Integer id = getSelectedTaskId();
        if (id == null) {
            return;
        }
        try {
            controller.toggleTaskStatus(id);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDelete() {
        Integer id = getSelectedTaskId();
        if (id == null) {
            return;
        }
        try {
            controller.deleteTask(id);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUndo() {
        controller.undo();
        updateHistoryButtons();
    }

    private void handleRedo() {
        controller.redo();
        updateHistoryButtons();
    }

    private void handleExport(boolean csv) {
        try {
            Path path = csv ? controller.exportToCsv() : controller.exportToJson();
            JOptionPane.showMessageDialog(this,
                    "Exported successfully to:\n" + path,
                    csv ? "CSV Export (Adapter)" : "JSON Export (Adapter)",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JPanel buildTaskForm(JTextField titleField, JTextField descField,
                                        JComboBox<Priority> prioBox, JTextField dueField,
                                        JTextField catField, JTextField tagsField) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        String[] labels = {
            "Title (required):", "Description:", "Priority:",
            "Due Date (YYYY-MM-DD):", "Category:", "Tags (comma-separated):"
        };
        java.awt.Component[] fields = {
            titleField, descField, prioBox, dueField, catField, tagsField
        };

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            panel.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(fields[i], gbc);
            gbc.fill = GridBagConstraints.NONE;
        }
        return panel;
    }
}
