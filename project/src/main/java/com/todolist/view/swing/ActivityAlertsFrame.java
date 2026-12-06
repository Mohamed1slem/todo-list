package com.todolist.view.swing;

import com.todolist.model.Priority;
import com.todolist.model.Task;
import com.todolist.model.observer.TaskEvent;
import com.todolist.model.observer.TaskObserver;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * <b>Behavioral Pattern (Observer): Concrete Observer #3 (Live Activity & Alerts Window).</b>
 *
 * <p>Independent Swing window that listens to {@link com.todolist.model.TaskModel} broadcasts,
 * displays a real-time feed of every {@link TaskEvent}, and highlights overdue or high-priority
 * pending task alerts automatically.</p>
 */
public class ActivityAlertsFrame extends JFrame implements TaskObserver {

    private final JLabel alertBanner;
    private final JTextArea eventFeedArea;

    public ActivityAlertsFrame(List<Task> initialTasks) {
        super("Activity & Deadline Alerts — Observer #3");

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(420, 260);
        setMinimumSize(new Dimension(380, 220));
        setLayout(new BorderLayout(8, 8));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(122, 46, 58));
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel title = new JLabel("Live Activity Stream & Alerts");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        JLabel subtitle = new JLabel("Subscriber #3 — Real-time TaskEvent feed + Audit trail");
        subtitle.setForeground(new Color(245, 215, 220));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 11));
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        // Alert banner
        alertBanner = new JLabel();
        alertBanner.setOpaque(true);
        alertBanner.setFont(new Font("SansSerif", Font.BOLD, 12));
        alertBanner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        // Event log feed
        eventFeedArea = new JTextArea();
        eventFeedArea.setEditable(false);
        eventFeedArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        eventFeedArea.setText("Subscribed to TaskModel (Subject). Waiting for events...\n");

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setBorder(BorderFactory.createEmptyBorder(4, 10, 10, 10));
        body.add(alertBanner, BorderLayout.NORTH);
        body.add(new JScrollPane(eventFeedArea), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        refreshAlerts(initialTasks);
    }

    @Override
    public void onTasksChanged(TaskEvent event) {
        Runnable updateUi = () -> {
            eventFeedArea.append(event.formatLogLine() + "\n");
            eventFeedArea.setCaretPosition(eventFeedArea.getDocument().getLength());
            refreshAlerts(event.getSnapshot());
        };
        if (SwingUtilities.isEventDispatchThread()) {
            updateUi.run();
        } else {
            SwingUtilities.invokeLater(updateUi);
        }
    }

    private void refreshAlerts(List<Task> tasks) {
        LocalDate today = LocalDate.now();
        int overdueCount = 0;
        int highPendingCount = 0;

        for (Task task : tasks) {
            if (!task.isCompleted()) {
                if (task.getDueDate() != null && task.getDueDate().isBefore(today)) {
                    overdueCount++;
                }
                if (task.getPriority() == Priority.HIGH) {
                    highPendingCount++;
                }
            }
        }

        if (overdueCount > 0) {
            alertBanner.setBackground(new Color(253, 232, 232));
            alertBanner.setForeground(new Color(155, 28, 28));
            alertBanner.setText("ALERT: " + overdueCount + " overdue task(s) | "
                    + highPendingCount + " high-priority pending");
        } else if (highPendingCount > 0) {
            alertBanner.setBackground(new Color(254, 243, 199));
            alertBanner.setForeground(new Color(146, 64, 14));
            alertBanner.setText("NOTICE: " + highPendingCount + " high-priority task(s) pending");
        } else {
            alertBanner.setBackground(new Color(220, 252, 231));
            alertBanner.setForeground(new Color(22, 101, 52));
            alertBanner.setText("ALL CLEAR: No overdue or high-priority pending tasks.");
        }
    }
}
