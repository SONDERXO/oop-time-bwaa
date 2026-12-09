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
    private final JTextField nameField = field();
    private final JTextField deadlineField = field();
    private final JTextField goalField = field();
    private final ButtonGroup diffGroup = new ButtonGroup();
    private final JToggleButton easyBtn = diffBtn("EASY");
    private final JToggleButton medBtn = diffBtn("MEDIUM");
    private final JToggleButton hardBtn = diffBtn("HARD");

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
        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBounds(32, 84, 800, 440);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(PixelAssets.SLATE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll);

        // form panel
        JPanel form = PixelAssets.panel(PixelAssets.NAVY, 4, 20);
        form.setLayout(null);
        form.setBounds(856, 84, 392, 440);
        add(form);

        JLabel nt = new JLabel("NEW TASK"); nt.setFont(PixelAssets.FONT_12); nt.setForeground(PixelAssets.LIME); nt.setBounds(20,20,200,16); form.add(nt);
        addLabel(form, "TASK NAME", 56); nameField.setBounds(20, 76, 344, 36); form.add(nameField);
        addLabel(form, "DEADLINE (yyyy-MM-dd HH:mm)", 126); deadlineField.setBounds(20, 146, 344, 36); form.add(deadlineField);
        addLabel(form, "DIFFICULTY", 196);
        easyBtn.setBounds(20,216,108,36); medBtn.setBounds(136,216,112,36); hardBtn.setBounds(256,216,108,36);
        diffGroup.add(easyBtn); diffGroup.add(medBtn); diffGroup.add(hardBtn); easyBtn.setSelected(true); styleDiffs();
        form.add(easyBtn); form.add(medBtn); form.add(hardBtn);
        addLabel(form, "GOAL (OPTIONAL name match)", 266); goalField.setBounds(20, 286, 344, 36); form.add(goalField);

        JButton create = PixelAssets.primaryButton("CREATE TASK", 344, 48);
        create.setFont(PixelAssets.FONT_11);
        create.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4));
        create.setBounds(20, 350, 344, 48);
        create.addActionListener(e -> createTask());
        form.add(create);

        refresh();
    }

    private void addLabel(JPanel p, String t, int y) { JLabel l=new JLabel(t); l.setFont(PixelAssets.FONT_9); l.setForeground(PixelAssets.MIST); l.setBounds(20,y,340,14); p.add(l); }
    private static JTextField field() { JTextField f=new JTextField(); f.setBackground(PixelAssets.NAVY); f.setForeground(PixelAssets.CLOUD); f.setCaretColor(PixelAssets.CLOUD); f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE,3), BorderFactory.createEmptyBorder(0,10,0,10))); f.setFont(PixelAssets.FONT_10); return f; }
    private static JToggleButton diffBtn(String t) { JToggleButton b=new JToggleButton(t); b.setFont(PixelAssets.FONT_9); b.setFocusPainted(false); b.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE,3)); b.setOpaque(true); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.addActionListener(e -> {}); return b; }
    private void styleDiffs() { styleDiff(easyBtn); styleDiff(medBtn); styleDiff(hardBtn); easyBtn.addActionListener(e->styleDiffs()); medBtn.addActionListener(e->styleDiffs()); hardBtn.addActionListener(e->styleDiffs()); }
    private void styleDiff(JToggleButton b){ boolean s=b.isSelected(); b.setBackground(s?PixelAssets.LIME:PixelAssets.NAVY); b.setForeground(s?PixelAssets.NAVY:PixelAssets.CLOUD); }

    private JButton tab(String name, int x, boolean active) {
        JButton b = new JButton(name);
        b.setBounds(x, 20, name.equals("COMPLETED")||name.equals("FAILED") ? 140 : 140, 40);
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
        gm.getTaskManager().checkExpirations(LocalDateTime.now());
        listPanel.removeAll();
        List<Task> tasks = gm.getTaskManager().filterByStatus(filter);
        if (tasks.isEmpty()) {
            JLabel empty = new JLabel("No " + filter + " tasks.");
            empty.setFont(PixelAssets.FONT_10);
            empty.setForeground(PixelAssets.MIST);
            empty.setBorder(BorderFactory.createEmptyBorder(20,8,8,8));
            listPanel.add(empty);
        }
        for (Task t : tasks) {
            listPanel.add(taskRow(t));
            listPanel.add(Box.createVerticalStrut(12));
        }
        listPanel.revalidate(); listPanel.repaint();
    }

    private JPanel taskRow(final Task t) {
        JPanel row = new JPanel(null);
        row.setBackground(PixelAssets.NAVY);
        row.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 4));
        row.setMaximumSize(new Dimension(800, 72));
        row.setPreferredSize(new Dimension(800, 72));
        row.setMinimumSize(new Dimension(800, 72));

        JLabel badge = new JLabel(t.getDifficulty().toUpperCase(), SwingConstants.CENTER);
        badge.setOpaque(true);
        badge.setFont(PixelAssets.FONT_9);
        badge.setForeground(PixelAssets.NAVY);
        badge.setBackground("easy".equals(t.getDifficulty()) ? PixelAssets.LIME : ("medium".equals(t.getDifficulty()) ? PixelAssets.YELLOW : PixelAssets.ORANGE));
        badge.setBounds(16, 20, 88, 28);
        row.add(badge);

        JLabel name = new JLabel(t.getName());
        name.setFont(PixelAssets.FONT_11); name.setForeground(PixelAssets.CLOUD);
        name.setBounds(120, 14, 420, 16); row.add(name);

        String due = t.getDeadline() == null ? "-" : "Due " + t.getDeadline().format(FMT);
        JLabel meta = new JLabel(due);
        meta.setFont(PixelAssets.FONT_9);
        meta.setForeground((t.getStatus()==TaskStatus.ACTIVE && t.getDeadline()!=null && t.getDeadline().isBefore(LocalDateTime.now().plusHours(6))) ? PixelAssets.ORANGE : PixelAssets.MIST);
        meta.setBounds(120, 40, 420, 14); row.add(meta);

        if (t.getGoalId() != null) {
            Goal g = gm.getGoal(t.getGoalId());
            if (g != null) {
                JLabel chip = new JLabel("GOAL: " + g.getName().toUpperCase());
                chip.setOpaque(true); chip.setBackground(PixelAssets.PURPLE); chip.setForeground(PixelAssets.CLOUD);
                chip.setFont(PixelAssets.FONT_8); chip.setBounds(420, 38, Math.min(260, 12 + chip.getText().length()*7), 18);
                row.add(chip);
            }
        }

        // reward
        JLabel coin = new JLabel("+" + t.coinReward());
        coin.setFont(PixelAssets.FONT_12); coin.setForeground(PixelAssets.YELLOW);
        coin.setBounds(560, 26, 70, 16); row.add(coin);
        BufferedImage ci = PixelAssets.image("assets/items/coin.png");
        if (ci != null) { JLabel ic = new JLabel(new ImageIcon(PixelAssets.scaleNearest(ci,20,20))); ic.setBounds(536,24,20,20); row.add(ic); }

        if (t.getStatus() == TaskStatus.ACTIVE) {
            JButton complete = PixelAssets.primaryButton("COMPLETE", 140, 40);
            complete.setBounds(640, 14, 140, 40);
            complete.addActionListener(e -> {
                ActionResult r = gm.completeTask(t.getTaskId());
                if (!r.success) JOptionPane.showMessageDialog(this, r.message, "Cannot complete", JOptionPane.WARNING_MESSAGE);
                if (onChange != null) onChange.run();
                refresh();
            });
            row.add(complete);
        } else {
            JLabel st = new JLabel(t.getStatus().name());
            st.setFont(PixelAssets.FONT_9); st.setForeground(PixelAssets.MIST); st.setBounds(660, 28, 120, 14); row.add(st);
        }
        return row;
    }

    private void createTask() {
        try {
            String name = nameField.getText().trim();
            String dl = deadlineField.getText().trim();
            if (name.isEmpty()) throw new IllegalArgumentException("Task name cannot be empty.");
            if (dl.isEmpty()) throw new IllegalArgumentException("Deadline is required (yyyy-MM-dd HH:mm).");
            LocalDateTime deadline;
            try { deadline = LocalDateTime.parse(dl, FMT); }
            catch (Exception ex) { throw new IllegalArgumentException("Deadline must be in yyyy-MM-dd HH:mm format."); }
            String diff = hardBtn.isSelected() ? "hard" : (medBtn.isSelected() ? "medium" : "easy");
            String goalName = goalField.getText().trim();
            String goalId = null;
            if (!goalName.isEmpty()) {
                for (Goal g : gm.listGoals()) { if (g.getName().equalsIgnoreCase(goalName)) { goalId = g.getGoalId(); break; } }
            }
            Task t = gm.getTaskManager().createTask(diff, name, "", deadline, goalId);
            if (goalId != null) { Goal g = gm.getGoal(goalId); if (g != null) g.addTask(t.getTaskId()); }
            nameField.setText(""); deadlineField.setText(""); goalField.setText(""); easyBtn.setSelected(true); styleDiffs();
            if (onChange != null) onChange.run();
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot create task", JOptionPane.ERROR_MESSAGE);
        }
    }
}
