package ui;

import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import core.ActionResult;
import core.GameManager;
import tasks.Task;
import tasks.TaskStatus;

public class TaskManagementPanel extends JPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final GameManager gm;
    private final Runnable onChange;

    private final DefaultTableModel model;
    private final JTable table;
    private final JComboBox<String> filterBox = new JComboBox<String>(new String[] {"all", "active", "completed", "failed"});
    private final JTextField nameField = new JTextField();
    private final JTextField descField = new JTextField();
    private final JTextField deadlineField = new JTextField();
    private final JComboBox<String> difficultyBox = new JComboBox<String>(new String[] {"easy", "medium", "hard"});
    private final JLabel statusLabel = new JLabel(" ");

    public TaskManagementPanel(GameManager gm, Runnable onChange) {
        super(new BorderLayout(10, 10));
        this.gm = gm;
        this.onChange = onChange;

        model = new DefaultTableModel(new Object[] {"ID", "Name", "Difficulty", "Deadline", "Status", "Reward"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);

        JPanel top = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Tasks");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        top.add(title, BorderLayout.WEST);
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        filterPanel.add(new JLabel("Filter:"));
        filterPanel.add(filterBox);
        top.add(filterPanel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        JPanel form = new JPanel(new GridLayout(2, 4, 8, 4));
        form.setBorder(BorderFactory.createTitledBorder("Create / Edit Task"));
        form.add(new JLabel("Name"));
        form.add(new JLabel("Description"));
        form.add(new JLabel("Deadline (yyyy-MM-dd HH:mm)"));
        form.add(new JLabel("Difficulty"));
        form.add(nameField);
        form.add(descField);
        form.add(deadlineField);
        form.add(difficultyBox);
        bottom.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton createBtn = new JButton("Create");
        JButton updateBtn = new JButton("Update Selected");
        JButton deleteBtn = new JButton("Delete Selected");
        JButton completeBtn = new JButton("Complete Selected");
        JButton refreshBtn = new JButton("Refresh");
        JButton clearBtn = new JButton("Clear Form");
        actions.add(createBtn); actions.add(updateBtn); actions.add(deleteBtn); actions.add(completeBtn); actions.add(refreshBtn); actions.add(clearBtn);
        JPanel south = new JPanel(new BorderLayout());
        south.add(actions, BorderLayout.NORTH);
        south.add(statusLabel, BorderLayout.SOUTH);
        bottom.add(south, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        filterBox.addActionListener(e -> refreshList());
        table.getSelectionModel().addListSelectionListener(e -> onSelect());
        createBtn.addActionListener(e -> createTask());
        updateBtn.addActionListener(e -> updateTask());
        deleteBtn.addActionListener(e -> deleteTask());
        completeBtn.addActionListener(e -> completeTask());
        refreshBtn.addActionListener(e -> refreshList());
        clearBtn.addActionListener(e -> clearForm());

        refreshList();
    }

    private void notifyChange(String msg) {
        statusLabel.setText(msg);
        if (onChange != null) onChange.run();
    }

    private String selectedTaskId() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        return String.valueOf(model.getValueAt(row, 0));
    }

    private void onSelect() {
        String id = selectedTaskId();
        if (id == null) return;
        Task t = gm.getTaskManager().getTask(id);
        if (t == null) return;
        nameField.setText(t.getName());
        descField.setText(t.getDescription());
        deadlineField.setText(t.getDeadline() == null ? "" : t.getDeadline().format(FMT));
        difficultyBox.setSelectedItem(t.getDifficulty());
    }

    public void refreshList() {
        if (gm.processExpiredTasks(LocalDateTime.now()) && onChange != null) onChange.run();
        model.setRowCount(0);
        String filter = String.valueOf(filterBox.getSelectedItem());
        List<Task> tasks = "all".equals(filter) ? gm.getTaskManager().listTasks() : gm.getTaskManager().filterByStatus(filter);
        for (Task t : tasks) {
            String dl = t.getDeadline() == null ? "-" : t.getDeadline().format(FMT);
            String reward = t.coinReward() + "c / +" + t.happinessReward() + "hp";
            model.addRow(new Object[] {t.getTaskId(), t.getName(), t.getDifficulty(), dl, t.getStatus().name().toLowerCase(), reward});
        }
    }

    private LocalDateTime parseDeadline(boolean required) {
        String raw = deadlineField.getText().trim();
        if (raw.isEmpty()) {
            if (required) throw new IllegalArgumentException("Deadline is required.");
            return null;
        }
        try {
            return LocalDateTime.parse(raw, FMT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Deadline must be in yyyy-MM-dd HH:mm format.");
        }
    }

    private void createTask() {
        try {
            Task t = gm.getTaskManager().createTask(String.valueOf(difficultyBox.getSelectedItem()), nameField.getText(), descField.getText(), parseDeadline(true), null);
            notifyChange("Created task: " + t.getName());
            clearForm();
            refreshList();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot create task", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTask() {
        String id = selectedTaskId();
        if (id == null) { JOptionPane.showMessageDialog(this, "Select a task to update."); return; }
        try {
            Task t = gm.getTaskManager().getTask(id);
            if (t == null) throw new IllegalArgumentException("Selected task no longer exists.");
            String name = nameField.getText().trim();
            String desc = descField.getText().trim();
            LocalDateTime dl = parseDeadline(false);
            if (!name.isEmpty() || desc != null) gm.getTaskManager().editTask(id, name.isEmpty() ? null : name, desc, null);
            if (dl != null) {
                if (t.getStatus() == TaskStatus.COMPLETED) throw new IllegalStateException("Completed tasks cannot be rescheduled.");
                gm.getTaskManager().rescheduleTask(id, dl);
            }
            notifyChange("Updated task: " + t.getName());
            refreshList();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot update task", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteTask() {
        String id = selectedTaskId();
        if (id == null) { JOptionPane.showMessageDialog(this, "Select a task to delete."); return; }
        Task t = gm.getTaskManager().getTask(id);
        if (t == null) return;
        int ok = JOptionPane.showConfirmDialog(this, "Delete '" + t.getName() + "'?", "Delete task", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        gm.getTaskManager().deleteTask(id);
        notifyChange("Deleted task: " + t.getName());
        clearForm();
        refreshList();
    }

    private void completeTask() {
        String id = selectedTaskId();
        if (id == null) { JOptionPane.showMessageDialog(this, "Select a task to complete."); return; }
        ActionResult res = gm.completeTask(id);
        if (res.success) {
            notifyChange(res.message + " (+" + res.coinsDelta + " coins, +" + res.happinessDelta + " happiness)");
        } else {
            JOptionPane.showMessageDialog(this, res.message, "Cannot complete task", JOptionPane.WARNING_MESSAGE);
        }
        refreshList();
    }

    private void clearForm() {
        table.clearSelection();
        nameField.setText("");
        descField.setText("");
        deadlineField.setText("");
        difficultyBox.setSelectedIndex(0);
    }
}
