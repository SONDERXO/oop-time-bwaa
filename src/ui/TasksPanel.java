package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.*;

import core.ActionResult;
import core.GameManager;
import goals.Goal;
import tasks.Task;
import tasks.TaskStatus;

public class TasksPanel extends JPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final GameManager gm;
    private final Runnable onChange;
    private String filter = "active";

    private final JPanel listPanel = new JPanel();
    private final JTextField nameField = field("What do you need to do?");
    private final JTextField deadlineField = field("yyyy-MM-dd HH:mm");
    private final JComboBox<String> goalCombo = new JComboBox<String>();
    private final ButtonGroup diffGroup = new ButtonGroup();
    private final JToggleButton easyBtn = diffBtn("EASY");
    private final JToggleButton medBtn = diffBtn("MEDIUM");
    private final JToggleButton hardBtn = diffBtn("HARD");
    private final JLabel formMsg = new JLabel(" ");

    public TasksPanel(GameManager gm, Runnable onChange) {
        this.gm = gm; this.onChange = onChange;
        setLayout(null);
        setBackground(PixelAssets.SLATE);
        setPreferredSize(new Dimension(1280, 552));

        JLabel title = new JLabel("TASKS");
        title.setFont(PixelAssets.FONT_18);
        title.setForeground(PixelAssets.YELLOW);
        title.setBounds(32, 28, 140, 24);
        add(title);

        add(tab("ACTIVE", 192, true));
        add(tab("COMPLETED", 352, false));
        add(tab("FAILED", 512, false));

        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(PixelAssets.SLATE);
        listPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 8));
        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBounds(32, 84, 800, 440);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(PixelAssets.SLATE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(scroll);

        // form panel
        JPanel form = PixelAssets.panel(PixelAssets.NAVY, 4, 20);
        form.setLayout(null);
        form.setBounds(856, 84, 392, 440);
        add(form);

        JLabel nt = new JLabel("NEW TASK");
        nt.setFont(PixelAssets.FONT_12);
        nt.setForeground(PixelAssets.LIME);
        nt.setBounds(20, 18, 200, 16);
        form.add(nt);

        addLabel(form, "TASK NAME", 48);
        nameField.setBounds(20, 66, 344, 36);
        form.add(nameField);

        addLabel(form, "DEADLINE", 112);
        deadlineField.setBounds(20, 130, 344, 36);
        deadlineField.setText(defaultDeadline());
        form.add(deadlineField);

        JButton todayBtn = smallBtn("TODAY");
        todayBtn.setBounds(20, 172, 108, 28);
        todayBtn.addActionListener(e -> deadlineField.setText(LocalDateTime.now().withHour(18).withMinute(0).withSecond(0).withNano(0).format(FMT)));
        form.add(todayBtn);
        JButton tomorrowBtn = smallBtn("TOMORROW");
        tomorrowBtn.setBounds(136, 172, 112, 28);
        tomorrowBtn.addActionListener(e -> deadlineField.setText(defaultDeadline()));
        form.add(tomorrowBtn);
        JButton weekBtn = smallBtn("+1 WEEK");
        weekBtn.setBounds(256, 172, 108, 28);
        weekBtn.addActionListener(e -> deadlineField.setText(LocalDateTime.now().plusDays(7).withHour(18).withMinute(0).withSecond(0).withNano(0).format(FMT)));
        form.add(weekBtn);

        addLabel(form, "DIFFICULTY", 212);
        easyBtn.setBounds(20, 230, 108, 36);
        medBtn.setBounds(136, 230, 112, 36);
        hardBtn.setBounds(256, 230, 108, 36);
        diffGroup.add(easyBtn); diffGroup.add(medBtn); diffGroup.add(hardBtn);
        easyBtn.setSelected(true);
        easyBtn.addActionListener(e -> styleDiffs());
        medBtn.addActionListener(e -> styleDiffs());
        hardBtn.addActionListener(e -> styleDiffs());
        styleDiffs();
        form.add(easyBtn); form.add(medBtn); form.add(hardBtn);

        addLabel(form, "GOAL (OPTIONAL)", 276);
        goalCombo.setBounds(20, 294, 344, 34);
        goalCombo.setBackground(PixelAssets.SLATE);
        goalCombo.setForeground(PixelAssets.CLOUD);
        goalCombo.setFont(PixelAssets.FONT_9);
        goalCombo.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 2));
        goalCombo.setFocusable(false);
        form.add(goalCombo);

        formMsg.setFont(PixelAssets.FONT_8);
        formMsg.setForeground(PixelAssets.MIST);
        formMsg.setBounds(20, 334, 344, 14);
        form.add(formMsg);

        JButton create = PixelAssets.primaryButton("CREATE TASK", 344, 48);
        create.setFont(PixelAssets.FONT_11);
        create.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4));
        create.setBounds(20, 354, 344, 48);
        create.addActionListener(e -> createTask());
        form.add(create);

        refreshGoalCombo();
        refresh();
    }

    private static String defaultDeadline() {
        return LocalDateTime.now().plusDays(1).withHour(18).withMinute(0).withSecond(0).withNano(0).format(FMT);
    }

    private void addLabel(JPanel p, String t, int y) {
        JLabel l = new JLabel(t);
        l.setFont(PixelAssets.FONT_9);
        l.setForeground(PixelAssets.MIST);
        l.setBounds(20, y, 340, 14);
        p.add(l);
    }

    private static JTextField field(String placeholder) {
        JTextField f = new JTextField();
        f.setBackground(PixelAssets.NAVY);
        f.setForeground(PixelAssets.CLOUD);
        f.setCaretColor(PixelAssets.CLOUD);
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 3), BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        f.setFont(PixelAssets.FONT_10);
        f.setToolTipText(placeholder);
        return f;
    }

    private static JToggleButton diffBtn(String t) {
        JToggleButton b = new JToggleButton(t);
        b.setFont(PixelAssets.FONT_9);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 3));
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JButton smallBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(PixelAssets.FONT_8);
        b.setBackground(PixelAssets.SLATE);
        b.setForeground(PixelAssets.CLOUD);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 2));
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void styleDiffs() {
        styleDiff(easyBtn);
        styleDiff(medBtn);
        styleDiff(hardBtn);
    }

    private void styleDiff(JToggleButton b) {
        boolean s = b.isSelected();
        b.setBackground(s ? PixelAssets.LIME : PixelAssets.NAVY);
        b.setForeground(s ? PixelAssets.NAVY : PixelAssets.CLOUD);
    }

    private JButton tab(String name, int x, boolean active) {
        JButton b = new JButton(name);
        b.setBounds(x, 20, 140, 40);
        b.setFont(PixelAssets.FONT_10);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 4));
        b.setOpaque(true);
        b.setBackground(active ? PixelAssets.LIME : PixelAssets.NAVY);
        b.setForeground(active ? PixelAssets.NAVY : PixelAssets.CLOUD);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> { filter = name.toLowerCase(); refreshTabs(); refresh(); });
        b.putClientProperty("tabName", name.toLowerCase());
        return b;
    }

    private void refreshTabs() {
        for (Component c : getComponents()) {
            if (c instanceof JButton && ((JButton)c).getClientProperty("tabName") != null) {
                boolean active = filter.equals(((JButton)c).getClientProperty("tabName"));
                c.setBackground(active ? PixelAssets.LIME : PixelAssets.NAVY);
                c.setForeground(active ? PixelAssets.NAVY : PixelAssets.CLOUD);
            }
        }
    }

    public void refresh() {
        styleDiffs();
        refreshGoalCombo();
        gm.getTaskManager().checkExpirations(LocalDateTime.now());
        listPanel.removeAll();
        List<Task> tasks = gm.getTaskManager().filterByStatus(filter);
        if (tasks.isEmpty()) {
            JPanel emptyWrap = new JPanel(new BorderLayout());
            emptyWrap.setOpaque(false);
            emptyWrap.setMaximumSize(new Dimension(780, 100));
            JLabel empty = new JLabel("No " + filter + " tasks. " + ("active".equals(filter) ? "Create one on the right!" : ""));
            empty.setFont(PixelAssets.FONT_10);
            empty.setForeground(PixelAssets.MIST);
            empty.setBorder(BorderFactory.createEmptyBorder(24, 12, 12, 12));
            emptyWrap.add(empty, BorderLayout.CENTER);
            listPanel.add(emptyWrap);
        }
        for (Task t : tasks) {
            listPanel.add(taskRow(t));
            listPanel.add(Box.createVerticalStrut(10));
        }
        listPanel.add(Box.createVerticalGlue());
        listPanel.revalidate(); listPanel.repaint();
    }

    private void refreshGoalCombo() {
        Object selected = goalCombo.getSelectedItem();
        goalCombo.removeAllItems();
        goalCombo.addItem("No goal");
        for (Goal g : gm.listGoals()) {
            goalCombo.addItem(g.getName());
        }
        if (selected != null) {
            for (int i = 0; i < goalCombo.getItemCount(); i++) {
                if (selected.equals(goalCombo.getItemAt(i))) { goalCombo.setSelectedIndex(i); break; }
            }
        }
    }

    private JPanel taskRow(final Task t) {
        JPanel row = new JPanel(null);
        row.setBackground(PixelAssets.NAVY);
        row.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 4));
        row.setMaximumSize(new Dimension(764, 76));
        row.setPreferredSize(new Dimension(764, 76));
        row.setMinimumSize(new Dimension(600, 76));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel badge = new JLabel(t.getDifficulty().toUpperCase(), SwingConstants.CENTER);
        badge.setOpaque(true);
        badge.setFont(PixelAssets.FONT_9);
        badge.setForeground(PixelAssets.NAVY);
        badge.setBackground("easy".equals(t.getDifficulty()) ? PixelAssets.LIME : ("medium".equals(t.getDifficulty()) ? PixelAssets.YELLOW : PixelAssets.ORANGE));
        badge.setBounds(14, 22, 84, 28);
        row.add(badge);

        JLabel name = new JLabel(t.getName());
        name.setFont(PixelAssets.FONT_11);
        name.setForeground(PixelAssets.CLOUD);
        name.setBounds(112, 14, 400, 16);
        row.add(name);

        String due = t.getDeadline() == null ? "No deadline" : "Due " + t.getDeadline().format(FMT);
        JLabel meta = new JLabel(due);
        meta.setFont(PixelAssets.FONT_9);
        meta.setForeground((t.getStatus() == TaskStatus.ACTIVE && t.getDeadline() != null && t.getDeadline().isBefore(LocalDateTime.now().plusHours(6))) ? PixelAssets.ORANGE : PixelAssets.MIST);
        meta.setBounds(112, 42, 250, 14);
        row.add(meta);

        if (t.getGoalId() != null) {
            Goal g = gm.getGoal(t.getGoalId());
            if (g != null) {
                String gname = g.getName();
                String text = "GOAL: " + (gname.length() > 14 ? gname.substring(0, 14) + "..." : gname).toUpperCase();
                JLabel chip = new JLabel(text, SwingConstants.CENTER);
                chip.setOpaque(true);
                chip.setBackground(PixelAssets.PURPLE);
                chip.setForeground(PixelAssets.CLOUD);
                chip.setFont(PixelAssets.FONT_8);
                chip.setBounds(368, 38, 170, 20);
                row.add(chip);
            }
        }

        // reward
        BufferedImage ci = PixelAssets.image("assets/items/coin.png");
        if (ci != null) {
            JLabel ic = new JLabel(new ImageIcon(PixelAssets.scaleNearest(ci, 20, 20)));
            ic.setBounds(548, 26, 20, 20);
            row.add(ic);
        }
        JLabel coin = new JLabel("+" + t.coinReward());
        coin.setFont(PixelAssets.FONT_12);
        coin.setForeground(PixelAssets.YELLOW);
        coin.setBounds(572, 27, 52, 18);
        row.add(coin);

        if (t.getStatus() == TaskStatus.ACTIVE) {
            JButton complete = PixelAssets.primaryButton("COMPLETE", 132, 40);
            complete.setBounds(624, 16, 126, 40);
            complete.addActionListener(e -> {
                ActionResult r = gm.completeTask(t.getTaskId());
                if (!r.success) JOptionPane.showMessageDialog(this, r.message, "Cannot complete task", JOptionPane.WARNING_MESSAGE);
                if (onChange != null) onChange.run();
                refresh();
            });
            row.add(complete);
        } else {
            JLabel st = new JLabel(t.getStatus().name(), SwingConstants.CENTER);
            st.setOpaque(true);
            st.setBackground(PixelAssets.SLATE);
            st.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 2));
            st.setFont(PixelAssets.FONT_9);
            st.setForeground(t.getStatus() == TaskStatus.COMPLETED ? PixelAssets.LIME : PixelAssets.ORANGE);
            st.setBounds(624, 22, 126, 28);
            row.add(st);
        }
        return row;
    }

    private void createTask() {
        try {
            String name = nameField.getText().trim();
            String dl = deadlineField.getText().trim();
            if (name.isEmpty()) {
                formMsg.setForeground(PixelAssets.ORANGE);
                formMsg.setText("Task name is required.");
                nameField.requestFocusInWindow();
                return;
            }
            if (dl.isEmpty()) {
                formMsg.setForeground(PixelAssets.ORANGE);
                formMsg.setText("Deadline is required.");
                deadlineField.requestFocusInWindow();
                return;
            }
            LocalDateTime deadline;
            try {
                deadline = LocalDateTime.parse(dl, FMT);
            } catch (Exception ex) {
                formMsg.setForeground(PixelAssets.ORANGE);
                formMsg.setText("Use format: yyyy-MM-dd HH:mm");
                deadlineField.requestFocusInWindow();
                return;
            }
            String diff = hardBtn.isSelected() ? "hard" : (medBtn.isSelected() ? "medium" : "easy");
            String goalName = (String) goalCombo.getSelectedItem();
            String goalId = null;
            if (goalName != null && !"No goal".equals(goalName)) {
                for (Goal g : gm.listGoals()) {
                    if (g.getName().equalsIgnoreCase(goalName)) { goalId = g.getGoalId(); break; }
                }
            }
            Task t = gm.getTaskManager().createTask(diff, name, "", deadline, goalId);
            if (goalId != null) {
                Goal g = gm.getGoal(goalId);
                if (g != null) g.addTask(t.getTaskId());
            }
            nameField.setText("");
            deadlineField.setText(defaultDeadline());
            goalCombo.setSelectedIndex(0);
            easyBtn.setSelected(true);
            styleDiffs();
            formMsg.setForeground(PixelAssets.LIME);
            formMsg.setText("Task created!");
            if (onChange != null) onChange.run();
            refresh();
            nameField.requestFocusInWindow();
        } catch (Exception ex) {
            formMsg.setForeground(PixelAssets.ORANGE);
            formMsg.setText(ex.getMessage());
        }
    }
}
