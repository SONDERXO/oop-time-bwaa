package ui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import core.GameManager;
import goals.Goal;
import tasks.Task;
import tasks.TaskStatus;

public class GoalManagementPanel extends JPanel {
    private final GameManager gm;
    private final Runnable onChange;

    private final DefaultTableModel goalModel;
    private final JTable goalTable;
    private final JTextField nameField = new JTextField();
    private final JTextField descField = new JTextField();
    private final JProgressBar progressBar = new JProgressBar(0, 100);
    private final JLabel progressLabel = new JLabel("No goal selected");
    private final DefaultListModel<String> taskListModel = new DefaultListModel<String>();
    private final JList<String> taskList = new JList<String>(taskListModel);
    private final JComboBox<String> taskCombo = new JComboBox<String>();
    private final JLabel statusLabel = new JLabel(" ");

    public GoalManagementPanel(GameManager gm, Runnable onChange) {
        super(new BorderLayout(10, 10));
        this.gm = gm;
        this.onChange = onChange;

        goalModel = new DefaultTableModel(new Object[] {"ID", "Name", "Progress", "Bonus"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        goalTable = new JTable(goalModel);
        goalTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        goalTable.getColumnModel().getColumn(0).setMinWidth(0);
        goalTable.getColumnModel().getColumn(0).setMaxWidth(0);

        JLabel title = new JLabel("Goals");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        add(title, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setLeftComponent(new JScrollPane(goalTable));

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 4));

        JPanel form = new JPanel(new GridLayout(2, 2, 6, 6));
        form.setBorder(BorderFactory.createTitledBorder("Create Goal"));
        form.add(new JLabel("Name")); form.add(nameField);
        form.add(new JLabel("Description")); form.add(descField);
        right.add(form);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton createBtn = new JButton("Create Goal");
        JButton deleteBtn = new JButton("Delete Selected");
        JButton refreshBtn = new JButton("Refresh");
        buttons.add(createBtn); buttons.add(deleteBtn); buttons.add(refreshBtn);
        right.add(buttons);

        JPanel progressPanel = new JPanel(new BorderLayout(4, 4));
        progressPanel.setBorder(BorderFactory.createTitledBorder("Progress"));
        progressPanel.add(progressBar, BorderLayout.NORTH);
        progressPanel.add(progressLabel, BorderLayout.CENTER);
        progressPanel.add(new JLabel("Bonus on goal completion: +50 coins, +20 happiness (once)"), BorderLayout.SOUTH);
        right.add(progressPanel);

        JPanel attach = new JPanel(new BorderLayout(6, 6));
        attach.setBorder(BorderFactory.createTitledBorder("Attach existing task to selected goal"));
        attach.add(taskCombo, BorderLayout.CENTER);
        JButton attachBtn = new JButton("Attach Task");
        attach.add(attachBtn, BorderLayout.EAST);
        right.add(attach);

        JPanel tasksPanel = new JPanel(new BorderLayout());
        tasksPanel.setBorder(BorderFactory.createTitledBorder("Tasks in selected goal"));
        tasksPanel.add(new JScrollPane(taskList), BorderLayout.CENTER);
        right.add(tasksPanel);
        right.add(statusLabel);

        split.setRightComponent(right);
        split.setDividerLocation(380);
        add(split, BorderLayout.CENTER);

        goalTable.getSelectionModel().addListSelectionListener(e -> refreshSelectedDetail());
        createBtn.addActionListener(e -> createGoal());
        deleteBtn.addActionListener(e -> deleteGoal());
        attachBtn.addActionListener(e -> attachTask());
        refreshBtn.addActionListener(e -> refresh());

        refresh();
    }

    private void notifyChange(String msg) {
        statusLabel.setText(msg);
        if (onChange != null) onChange.run();
    }

    private String selectedGoalId() {
        int row = goalTable.getSelectedRow();
        if (row < 0) return null;
        return String.valueOf(goalModel.getValueAt(row, 0));
    }

    public void refresh() {
        goalModel.setRowCount(0);
        List<Task> allTasks = gm.getTaskManager().listTasks();
        for (Goal g : gm.listGoals()) {
            int[] p = g.progress(allTasks);
            int pct = p[1] == 0 ? 0 : (p[0] * 100 / p[1]);
            String bonus = g.isBonusClaimed() ? "Claimed" : "Available (+50c/+20hp)";
            goalModel.addRow(new Object[] {g.getGoalId(), g.getName(), p[0] + "/" + p[1] + " (" + pct + "%)", bonus});
        }
        refreshTaskCombo();
        refreshSelectedDetail();
    }

    private void refreshTaskCombo() {
        taskCombo.removeAllItems();
        for (Task t : gm.getTaskManager().listTasks()) {
            if (t.getStatus() != TaskStatus.COMPLETED) {
                taskCombo.addItem(t.getName() + " [" + t.getDifficulty() + "] ::" + t.getTaskId());
            }
        }
    }

    private void refreshSelectedDetail() {
        taskListModel.clear();
        String goalId = selectedGoalId();
        Goal goal = goalId == null ? null : gm.getGoal(goalId);
        if (goal == null) {
            progressBar.setValue(0);
            progressLabel.setText("No goal selected");
            return;
        }
        List<Task> allTasks = gm.getTaskManager().listTasks();
        int[] p = goal.progress(allTasks);
        int pct = p[1] == 0 ? 0 : (p[0] * 100 / p[1]);
        progressBar.setValue(pct);
        progressLabel.setText(p[0] + "/" + p[1] + " tasks completed (" + pct + "%)");
        for (Task t : allTasks) {
            if (goal.getTaskIds().contains(t.getTaskId())) {
                taskListModel.addElement("[" + t.getStatus().name().toLowerCase() + "] " + t.getName() + " (" + t.getDifficulty() + ")");
            }
        }
    }

    private void createGoal() {
        try {
            Goal g = new Goal(nameField.getText(), descField.getText());
            gm.addGoal(g);
            nameField.setText(""); descField.setText("");
            notifyChange("Created goal: " + g.getName());
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot create goal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteGoal() {
        String id = selectedGoalId();
        if (id == null) { JOptionPane.showMessageDialog(this, "Select a goal to delete."); return; }
        Goal g = gm.getGoal(id);
        if (g == null) return;
        int ok = JOptionPane.showConfirmDialog(this, "Delete '" + g.getName() + "'? (Tasks remain)", "Delete goal", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        for (Task t : gm.getTaskManager().listTasks()) {
            if (id.equals(t.getGoalId())) t.setGoalId(null);
        }
        gm.removeGoal(id);
        notifyChange("Deleted goal: " + g.getName());
        refresh();
    }

    private void attachTask() {
        String goalId = selectedGoalId();
        if (goalId == null) { JOptionPane.showMessageDialog(this, "Select a goal first."); return; }
        String item = (String) taskCombo.getSelectedItem();
        if (item == null || !item.contains("::")) { JOptionPane.showMessageDialog(this, "Create a task first (Tasks tab)."); return; }
        String taskId = item.substring(item.indexOf("::") + 2);
        Task task = gm.getTaskManager().getTask(taskId);
        Goal goal = gm.getGoal(goalId);
        if (task == null || goal == null) { JOptionPane.showMessageDialog(this, "Task/goal not found."); return; }
        goal.addTask(taskId);
        task.setGoalId(goalId);
        notifyChange("Attached '" + task.getName() + "' to '" + goal.getName() + "'");
        refresh();
    }
}
