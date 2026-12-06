package com.todolist.view.swing;

import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.observer.TaskEvent;
import com.todolist.model.observer.TaskObserver;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * <b>Behavioral Pattern (Observer): Concrete Observer #2 (Live Statistics Dashboard Window).</b>
 *
 * <p>Independent Swing window displaying live task metrics (Total, Completed, Pending,
 * High Priority, Overdue), a completion progress bar, and a per-category breakdown.
 * Updates automatically via {@link TaskObserver#onTasksChanged(TaskEvent)} without any
 * reference to {@link TaskManagerFrame} or the Controller.</p>
 */
public class LiveStatsDashboardFrame extends JFrame implements TaskObserver {

    private final JLabel totalValue;
    private final JLabel completedValue;
    private final JLabel pendingValue;
    private final JLabel highPriorityValue;
    private final JLabel overdueValue;
    private final JProgressBar completionBar;
    private final JTextArea categoryBreakdown;

    public LiveStatsDashboardFrame(List<Task> initialTasks) {
        super("Live Stats Dashboard — Observer #2");

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(420, 300);
        setMinimumSize(new Dimension(380, 260));
        setLayout(new BorderLayout(10, 10));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(32, 92, 74));
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel title = new JLabel("Live Productivity Dashboard");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        JLabel subtitle = new JLabel("Subscriber #2 — Auto-synced from TaskModel");
        subtitle.setForeground(new Color(205, 236, 224));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 11));
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // Metric cards grid
        JPanel center = new JPanel(new BorderLayout(8, 10));
        center.setBorder(BorderFactory.createEmptyBorder(6, 12, 10, 12));

        JPanel cardsGrid = new JPanel(new GridLayout(1, 5, 6, 6));
        totalValue = createMetricCard(cardsGrid, "Total", new Color(27, 54, 93));
        completedValue = createMetricCard(cardsGrid, "Done", new Color(34, 139, 87));
        pendingValue = createMetricCard(cardsGrid, "Pending", new Color(180, 110, 20));
        highPriorityValue = createMetricCard(cardsGrid, "High", new Color(185, 50, 50));
        overdueValue = createMetricCard(cardsGrid, "Overdue", new Color(140, 25, 45));

        completionBar = new JProgressBar(0, 100);
        completionBar.setStringPainted(true);
        completionBar.setPreferredSize(new Dimension(100, 24));
        completionBar.setForeground(new Color(34, 139, 87));

        categoryBreakdown = new JTextArea(4, 20);
        categoryBreakdown.setEditable(false);
        categoryBreakdown.setFont(new Font("Monospaced", Font.PLAIN, 12));
        categoryBreakdown.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JScrollPane catScroll = new JScrollPane(categoryBreakdown);
        catScroll.setBorder(BorderFactory.createTitledBorder("Tasks by Category"));

        JPanel topMetrics = new JPanel(new BorderLayout(0, 8));
        topMetrics.add(cardsGrid, BorderLayout.NORTH);
        topMetrics.add(completionBar, BorderLayout.SOUTH);

        center.add(topMetrics, BorderLayout.NORTH);
        center.add(catScroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        updateMetrics(initialTasks);
    }

    private static JLabel createMetricCard(JPanel parent, String label, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 2));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 224, 230)),
                BorderFactory.createEmptyBorder(6, 4, 6, 4)));

        JLabel val = new JLabel("0", SwingConstants.CENTER);
        val.setFont(new Font("SansSerif", Font.BOLD, 18));
        val.setForeground(accent);

        JLabel caption = new JLabel(label, SwingConstants.CENTER);
        caption.setFont(new Font("SansSerif", Font.PLAIN, 11));
        caption.setForeground(new Color(90, 98, 110));

        card.add(val, BorderLayout.CENTER);
        card.add(caption, BorderLayout.SOUTH);
        parent.add(card);
        return val;
    }

    @Override
    public void onTasksChanged(TaskEvent event) {
        Runnable updateUi = () -> updateMetrics(event.getSnapshot());
        if (SwingUtilities.isEventDispatchThread()) {
            updateUi.run();
        } else {
            SwingUtilities.invokeLater(updateUi);
        }
    }

    private void updateMetrics(List<Task> tasks) {
        int total = tasks.size();
        int completed = 0;
        int high = 0;
        int overdue = 0;
        LocalDate today = LocalDate.now();
        Map<String, Integer> byCategory = new LinkedHashMap<>();

        for (Task task : tasks) {
            if (task.isCompleted()) {
                completed++;
            } else if (task.getDueDate() != null && task.getDueDate().isBefore(today)) {
                overdue++;
            }
            if (task.getPriority() == Priority.HIGH) {
                high++;
            }
            byCategory.merge(task.getCategory(), 1, Integer::sum);
        }

        int pending = total - completed;
        int percent = (total == 0) ? 0 : (int) Math.round((completed * 100.0) / total);

        totalValue.setText(String.valueOf(total));
        completedValue.setText(String.valueOf(completed));
        pendingValue.setText(String.valueOf(pending));
        highPriorityValue.setText(String.valueOf(high));
        overdueValue.setText(String.valueOf(overdue));

        completionBar.setValue(percent);
        completionBar.setString(percent + "% Completed (" + completed + "/" + total + ")");

        StringBuilder sb = new StringBuilder();
        if (byCategory.isEmpty()) {
            sb.append("(No tasks yet)");
        } else {
            for (Map.Entry<String, Integer> entry : byCategory.entrySet()) {
                sb.append(String.format("%-16s : %d task(s)%n", entry.getKey(), entry.getValue()));
            }
        }
        categoryBreakdown.setText(sb.toString());
    }
}
