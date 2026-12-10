package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

import core.GameManager;
import goals.Goal;
import tasks.Task;
import tasks.TaskStatus;

public class GoalsPanel extends JPanel {
    private final GameManager gm;
    private final Runnable onChange;
    private final JPanel listPanel = new JPanel();
    private final JTextField nameField = new JTextField();
    private final JPanel checklistPanel = new JPanel();
    private final List<JCheckBox> taskChecks = new ArrayList<JCheckBox>();

    public GoalsPanel(GameManager gm, Runnable onChange) {
        this.gm = gm; this.onChange = onChange;
        setLayout(null);
        setBackground(PixelAssets.SLATE);
        setPreferredSize(new Dimension(1280, 552));

        JLabel title = new JLabel("GOALS");
        title.setFont(PixelAssets.FONT_18);
        title.setForeground(PixelAssets.YELLOW);
        title.setBounds(32, 28, 200, 24);
        add(title);

        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(PixelAssets.SLATE);
        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBounds(32, 72, 800, 452);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(PixelAssets.SLATE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll);

        JPanel form = PixelAssets.panel(PixelAssets.NAVY, 4, 20);
        form.setLayout(null);
        form.setBounds(856, 72, 392, 452);
        add(form);

        JLabel nt = new JLabel("NEW GOAL"); nt.setFont(PixelAssets.FONT_12); nt.setForeground(PixelAssets.LIME); nt.setBounds(20,20,200,16); form.add(nt);
        JLabel nl = new JLabel("GOAL NAME"); nl.setFont(PixelAssets.FONT_9); nl.setForeground(PixelAssets.MIST); nl.setBounds(20,56,200,14); form.add(nl);
        nameField.setBounds(20, 76, 344, 36);
        nameField.setBackground(PixelAssets.NAVY); nameField.setForeground(PixelAssets.CLOUD); nameField.setCaretColor(PixelAssets.CLOUD);
        nameField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE,3), BorderFactory.createEmptyBorder(0,10,0,10)));
        nameField.setFont(PixelAssets.FONT_10);
        form.add(nameField);

        JLabel addL = new JLabel("ADD TASKS"); addL.setFont(PixelAssets.FONT_9); addL.setForeground(PixelAssets.MIST); addL.setBounds(20,126,200,14); form.add(addL);
        checklistPanel.setLayout(new BoxLayout(checklistPanel, BoxLayout.Y_AXIS));
        checklistPanel.setBackground(PixelAssets.NAVY);
        JScrollPane cscroll = new JScrollPane(checklistPanel);
        cscroll.setBounds(20, 146, 344, 170);
        cscroll.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 2));
        cscroll.getViewport().setBackground(PixelAssets.NAVY);
        form.add(cscroll);

        JTextArea bonus = new JTextArea("Bonus when all tasks are done: 50 coins + 20 happiness (needs 2+ tasks)");
        bonus.setFont(PixelAssets.FONT_9); bonus.setForeground(PixelAssets.YELLOW);
        bonus.setOpaque(false); bonus.setEditable(false); bonus.setFocusable(false);
        bonus.setLineWrap(true); bonus.setWrapStyleWord(true);
        bonus.setBorder(BorderFactory.createEmptyBorder());
        bonus.setBounds(20, 326, 344, 34); form.add(bonus);

        JButton create = PixelAssets.primaryButton("CREATE GOAL", 344, 48);
        create.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE,4)); create.setFont(PixelAssets.FONT_11);
        create.setBounds(20, 372, 344, 48);
        create.addActionListener(e -> { AudioManager.playClick(); createGoal(); });
        form.add(create);

        refresh();
    }

    public void refresh() {
        listPanel.removeAll();
        List<Task> allTasks = gm.getTaskManager().listTasks();
        List<Goal> goals = gm.listGoals();
        if (goals.isEmpty()) {
            JLabel empty = new JLabel("No goals yet.");
            empty.setFont(PixelAssets.FONT_10); empty.setForeground(PixelAssets.MIST);
            empty.setBorder(BorderFactory.createEmptyBorder(20,8,8,8));
            listPanel.add(empty);
        }
        for (Goal g : goals) {
            listPanel.add(goalCard(g, allTasks));
            listPanel.add(Box.createVerticalStrut(12));
        }
        listPanel.revalidate(); listPanel.repaint();
        refreshChecklist();
    }

    private JPanel goalCard(Goal g, List<Task> allTasks) {
        int[] p = g.progress(allTasks);
        int total = p[1]; int done = p[0];
        int pct = total == 0 ? 0 : (done * 100 / total);

        JPanel card = new JPanel(null);
        card.setBackground(PixelAssets.NAVY);
        card.setBorder(BorderFactory.createLineBorder(PixelAssets.DEEP, 4));
        card.setMaximumSize(new Dimension(800, 132));
        card.setPreferredSize(new Dimension(800, 132));
        card.setMinimumSize(new Dimension(800, 132));

        JLabel name = new JLabel(g.getName());
        name.setFont(PixelAssets.FONT_12); name.setForeground(PixelAssets.CLOUD);
        name.setBounds(16, 16, 400, 18); card.add(name);
        if (!g.getDescription().isEmpty()) name.setToolTipText(g.getDescription());

        if (g.isBonusClaimed()) {
            JLabel chip = new JLabel("BONUS CLAIMED", SwingConstants.CENTER);
            chip.setOpaque(true); chip.setBackground(PixelAssets.LIME); chip.setForeground(PixelAssets.NAVY);
            chip.setFont(PixelAssets.FONT_9); chip.setBounds(424, 12, 168, 28); card.add(chip);
        } else {
            JPanel chip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            chip.setBackground(PixelAssets.SLATE); chip.setBounds(424, 12, 168, 28);
            BufferedImage ci = PixelAssets.image("assets/items/coin.png");
            if (ci != null) chip.add(new JLabel(new ImageIcon(PixelAssets.scaleNearest(ci,16,16))));
            JLabel t = new JLabel("BONUS +50"); t.setFont(PixelAssets.FONT_10); t.setForeground(PixelAssets.YELLOW); chip.add(t);
            card.add(chip);
        }

        // progress bar
        JPanel barBg = new JPanel(null);
        barBg.setBackground(PixelAssets.SLATE);
        barBg.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4));
        barBg.setBounds(16, 52, 620, 24);
        JPanel fill = new JPanel();
        fill.setBackground(PixelAssets.LIME);
        fill.setBounds(0,0, (barBg.getWidth()-0) * pct / 100, 24);
        barBg.add(fill);
        card.add(barBg);

        JLabel count = new JLabel(done + "/" + total + " TASKS");
        count.setFont(PixelAssets.FONT_10); count.setForeground(PixelAssets.CLOUD);
        count.setBounds(650, 56, 130, 16); card.add(count);

        JLabel note = new JLabel(g.isBonusClaimed() ? "Goal complete! +50 coins and +20 happiness earned" : "Bonus: 50 coins + 20 happiness when all tasks (2+) are done");
        note.setFont(PixelAssets.FONT_9);
        note.setForeground(g.isBonusClaimed() ? PixelAssets.LIME : PixelAssets.YELLOW);
        note.setBounds(16, 96, 744, 20); card.add(note);

        JButton edit = PixelAssets.managementButton("EDIT", false);
        edit.setBounds(608, 12, 64, 28);
        edit.setToolTipText("Edit " + g.getName());
        edit.addActionListener(e -> editGoal(g));
        card.add(edit);

        JButton del = PixelAssets.managementButton("DELETE", true);
        del.setBounds(680, 12, 80, 28);
        del.setToolTipText("Delete " + g.getName());
        del.addActionListener(e -> { AudioManager.playClick();
            if (JOptionPane.showConfirmDialog(this, "Delete “" + g.getName() + "”? Its tasks will be kept.",
                    "Delete goal", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                gm.removeGoal(g.getGoalId());
                if (onChange != null) onChange.run();
                refresh();
            }
        });
        card.add(del);

        return card;
    }

    private void editGoal(Goal goal) {
        JTextField name = new JTextField(goal.getName(), 30);
        JTextField description = new JTextField(goal.getDescription(), 30);
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.add(new JLabel("Goal name"));
        fields.add(name);
        fields.add(new JLabel("Description"));
        fields.add(description);
        while (JOptionPane.showConfirmDialog(this, fields, "Edit goal",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                goal.setName(name.getText());
                goal.setDescription(description.getText());
                if (onChange != null) onChange.run();
                refresh();
                return;
            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(), "Cannot edit goal", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void refreshChecklist() {
        checklistPanel.removeAll();
        taskChecks.clear();
        List<Task> tasks = gm.getTaskManager().listTasks();
        for (Task t : tasks) {
            if (t.getStatus() != TaskStatus.ACTIVE || t.getGoalId() != null) continue;
            JCheckBox cb = new JCheckBox(t.getName());
            cb.setFont(PixelAssets.FONT_9);
            cb.setForeground(PixelAssets.CLOUD);
            cb.setBackground(PixelAssets.NAVY);
            cb.setFocusPainted(false);
            cb.putClientProperty("taskId", t.getTaskId());
            checklistPanel.add(cb);
            checklistPanel.add(Box.createVerticalStrut(6));
            taskChecks.add(cb);
        }
        if (taskChecks.isEmpty()) {
            JLabel none = new JLabel("No available tasks.");
            none.setFont(PixelAssets.FONT_9); none.setForeground(PixelAssets.MIST); none.setBackground(PixelAssets.NAVY);
            checklistPanel.add(none);
        }
        checklistPanel.revalidate(); checklistPanel.repaint();
    }

    private void createGoal() {
        try {
            Goal g = new Goal(nameField.getText(), "");
            gm.addGoal(g);
            for (JCheckBox cb : taskChecks) {
                if (cb.isSelected()) {
                    String tid = (String) cb.getClientProperty("taskId");
                    gm.attachTaskToGoal(tid, g.getGoalId());
                }
            }
            nameField.setText("");
            if (onChange != null) onChange.run();
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot create goal", JOptionPane.ERROR_MESSAGE);
        }
    }
}
