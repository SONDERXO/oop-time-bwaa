package ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.*;

import core.ActionResult;
import core.GameManager;
import goals.Goal;
import tasks.Task;
import tasks.TaskStatus;

public class TasksPanel extends JPanel {
    private static final String DUE_SOON = "due soon";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a");

    private final GameManager gm;
    private final Runnable onChange;
    private String filter = "active";
    private List<Task> shownDueSoon = List.of();

    private final JPanel listPanel = new JPanel();
    private final JTextField nameField = field("What do you need to do?");
    private final JSpinner dateSpinner;
    private final JSpinner timeSpinner;
    private final JComboBox<String> goalCombo = new JComboBox<String>();
    private final ButtonGroup diffGroup = new ButtonGroup();
    private final JToggleButton easyBtn = diffBtn("EASY");
    private final JToggleButton medBtn = diffBtn("MEDIUM");
    private final JToggleButton hardBtn = diffBtn("HARD");
    private final JLabel formMsg = new JLabel(" ");
    private final JLabel deadlinePreview = new JLabel(" ");
    private final JButton clearFailedButton = PixelAssets.managementButton("CLEAR FAILED", true);
    private final JLabel completionNotice = new JLabel(" ");
    private final Map<JLabel, Task> activeRewards = new LinkedHashMap<>();
    private final Timer rewardTimer = new Timer(1000, e -> {
        if (isShowing()) refreshRewardCountdowns();
    });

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
        add(tab("DUE SOON", 672, false));
        clearFailedButton.setBounds(856, 20, 152, 40);
        clearFailedButton.setToolTipText("Remove failed tasks across all difficulties");
        clearFailedButton.addActionListener(e -> clearFailedTasks());
        add(clearFailedButton);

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
        nt.setBounds(20, 16, 200, 16);
        form.add(nt);

        addLabel(form, "TASK NAME", 44);
        nameField.setBounds(20, 62, 344, 36);
        form.add(nameField);

        addLabel(form, "DUE DATE & TIME", 106);
        dateSpinner = makeDateSpinner();
        dateSpinner.setBounds(20, 124, 206, 36);
        form.add(dateSpinner);
        timeSpinner = makeTimeSpinner();
        timeSpinner.setBounds(234, 124, 130, 36);
        form.add(timeSpinner);

        JButton todayBtn = smallBtn("TODAY");
        todayBtn.setBounds(20, 166, 108, 28);
        todayBtn.addActionListener(e -> {
            LocalDateTime dt = LocalDateTime.now().withHour(18).withMinute(0).withSecond(0).withNano(0);
            if (dt.isBefore(LocalDateTime.now().plusMinutes(1))) {
                dt = LocalDateTime.now().plusHours(1).withSecond(0).withNano(0);
            }
            setDeadline(dt);
        });
        form.add(todayBtn);
        JButton tomorrowBtn = smallBtn("TOMORROW");
        tomorrowBtn.setBounds(136, 166, 112, 28);
        tomorrowBtn.addActionListener(e -> setDeadline(LocalDate.now().plusDays(1).atTime(18, 0)));
        form.add(tomorrowBtn);
        JButton weekBtn = smallBtn("+1 WEEK");
        weekBtn.setBounds(256, 166, 108, 28);
        weekBtn.addActionListener(e -> setDeadline(LocalDateTime.now().plusDays(7).withHour(18).withMinute(0).withSecond(0).withNano(0)));
        form.add(weekBtn);

        deadlinePreview.setFont(PixelAssets.FONT_8);
        deadlinePreview.setForeground(PixelAssets.MIST);
        deadlinePreview.setBounds(20, 198, 344, 14);
        form.add(deadlinePreview);

        addLabel(form, "DIFFICULTY", 218);
        easyBtn.setBounds(20, 236, 108, 36);
        medBtn.setBounds(136, 236, 112, 36);
        hardBtn.setBounds(256, 236, 108, 36);
        diffGroup.add(easyBtn); diffGroup.add(medBtn); diffGroup.add(hardBtn);
        easyBtn.setSelected(true);
        easyBtn.addActionListener(e -> styleDiffs());
        medBtn.addActionListener(e -> styleDiffs());
        hardBtn.addActionListener(e -> styleDiffs());
        styleDiffs();
        form.add(easyBtn); form.add(medBtn); form.add(hardBtn);

        addLabel(form, "GOAL (OPTIONAL)", 280);
        goalCombo.setBounds(20, 298, 344, 34);
        goalCombo.setBackground(PixelAssets.SLATE);
        goalCombo.setForeground(PixelAssets.CLOUD);
        goalCombo.setFont(PixelAssets.FONT_9);
        goalCombo.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 2));
        goalCombo.setFocusable(false);
        form.add(goalCombo);

        formMsg.setFont(PixelAssets.FONT_8);
        formMsg.setForeground(PixelAssets.MIST);
        formMsg.setBounds(20, 336, 344, 14);
        form.add(formMsg);

        JButton create = PixelAssets.primaryButton("CREATE TASK", 344, 48);
        create.setFont(PixelAssets.FONT_11);
        create.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 4));
        create.setBounds(20, 354, 344, 48);
        create.addActionListener(e -> { AudioManager.playClick(); createTask(); });
        form.add(create);

        completionNotice.setFont(PixelAssets.FONT_8);
        completionNotice.setBounds(20, 409, 344, 16);
        form.add(completionNotice);

        setDeadline(defaultDeadline());
        refreshGoalCombo();
        refresh();
    }

    private static LocalDateTime defaultDeadline() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime evening = now.toLocalDate().atTime(18, 0);
        return evening.isAfter(now.plusMinutes(1)) ? evening : now.plusMinutes(30).withSecond(0).withNano(0);
    }

    private JSpinner makeDateSpinner() {
        Date todayStart = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        SpinnerDateModel model = new SpinnerDateModel(new Date(), todayStart, null, java.util.Calendar.DAY_OF_MONTH);
        JSpinner spinner = new JSpinner(model);
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "dd-MM-yyyy");
        spinner.setEditor(editor);
        styleSpinner(spinner);
        // Select day field first (not year) when focused.
        final javax.swing.JFormattedTextField tf = editor.getTextField();
        tf.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override public void run() {
                        String text = tf.getText();
                        if (text != null && text.length() >= 2) {
                            tf.select(0, 2); // dd
                        }
                    }
                });
            }
        });
        spinner.addChangeListener(e -> updateDeadlinePreview());
        return spinner;
    }

    private JSpinner makeTimeSpinner() {
        SpinnerDateModel model = new SpinnerDateModel(new Date(), null, null, java.util.Calendar.MINUTE);
        JSpinner spinner = new JSpinner(model);
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "hh:mm a");
        spinner.setEditor(editor);
        styleSpinner(spinner);
        spinner.addChangeListener(e -> updateDeadlinePreview());
        return spinner;
    }

    private void styleSpinner(JSpinner spinner) {
        spinner.setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 3));
        spinner.setFont(PixelAssets.FONT_10);
        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DateEditor) {
            JSpinner.DateEditor de = (JSpinner.DateEditor) editor;
            de.getTextField().setBackground(PixelAssets.NAVY);
            de.getTextField().setForeground(PixelAssets.CLOUD);
            de.getTextField().setCaretColor(PixelAssets.CLOUD);
            de.getTextField().setFont(PixelAssets.FONT_10);
            de.getTextField().setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 4));
        }
        spinner.setBackground(PixelAssets.NAVY);
        for (Component c : spinner.getComponents()) {
            if (c instanceof JButton) {
                c.setBackground(PixelAssets.SLATE);
                c.setForeground(PixelAssets.CLOUD);
                ((JButton) c).setBorder(BorderFactory.createLineBorder(PixelAssets.OUTLINE, 1));
            }
        }
    }

    private void setDeadline(LocalDateTime dt) {
        if (dt == null) dt = defaultDeadline();
        if (dt.isBefore(LocalDateTime.now().plusMinutes(1))) {
            dt = LocalDateTime.now().plusMinutes(30).withSecond(0).withNano(0);
        }
        Date datePart = Date.from(dt.toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date timePart = Date.from(dt.atZone(ZoneId.systemDefault()).toInstant());
        dateSpinner.setValue(datePart);
        timeSpinner.setValue(timePart);
        updateDeadlinePreview();
    }

    private LocalDateTime readDeadline() {
        Date d = (Date) dateSpinner.getValue();
        Date t = (Date) timeSpinner.getValue();
        LocalDate date = d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalTime time = t.toInstant().atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0);
        return LocalDateTime.of(date, time);
    }

    private void updateDeadlinePreview() {
        try {
            LocalDateTime dt = readDeadline();
            deadlinePreview.setText("Due: " + dt.format(DATE_FMT) + " at " + dt.format(TIME_FMT));
        } catch (Exception ignored) {
            deadlinePreview.setText(" ");
        }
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
        b.addActionListener(e -> selectFilter(name.toLowerCase(java.util.Locale.ROOT)));
        b.putClientProperty("tabName", name.toLowerCase(java.util.Locale.ROOT));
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
        if (isDisplayable() && !gm.processExpirations(LocalDateTime.now()).isEmpty() && onChange != null) onChange.run();
        clearFailedButton.setEnabled(!gm.getTaskManager().filterByStatus("failed").isEmpty());
        if (DUE_SOON.equals(filter)) {
            shownDueSoon = gm.getTaskManager().listDueSoon(LocalDateTime.now());
            renderTasks(shownDueSoon);
        } else {
            renderTasks(gm.getTaskManager().filterByStatus(filter));
        }
    }

    public void showDueSoon() {
        selectFilter(DUE_SOON);
    }

    public void showFailed() {
        selectFilter("failed");
    }

    public void refreshDueSoon(LocalDateTime now) {
        if (!isShowing() || !DUE_SOON.equals(filter)) return;
        List<Task> dueSoon = gm.getTaskManager().listDueSoon(now);
        if (dueSoon.equals(shownDueSoon)) return;
        shownDueSoon = dueSoon;
        renderTasks(shownDueSoon);
    }

    @Override public void addNotify() {
        super.addNotify();
        rewardTimer.start();
    }

    @Override public void removeNotify() {
        rewardTimer.stop();
        super.removeNotify();
    }

    private void refreshRewardCountdowns() {
        LocalDateTime now = gm.getTaskManager().now();
        activeRewards.forEach((label, task) -> updateRewardLabel(label, task, now));
    }

    private void updateRewardLabel(JLabel label, Task task, LocalDateTime now) {
        Duration remaining = task.rewardWait(now);
        if (remaining.isZero()) {
            label.setText("+" + task.coinReward() + " COINS");
            label.setForeground(PixelAssets.YELLOW);
            label.setToolTipText("Coins earned when you complete this task, subject to the daily limit.");
        } else {
            long seconds = remaining.toSeconds() + (remaining.getNano() == 0 ? 0 : 1);
            String time = String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
            label.setText(task.coinReward() + " COINS IN " + time);
            label.setForeground(PixelAssets.MIST);
            label.setToolTipText(task.getDeadline() != null && task.getDeadline().isBefore(now.plus(remaining))
                    ? "This deadline is before the coin unlock time." : "Wait for the timer before completing to earn coins.");
        }
    }

    private void selectFilter(String selected) {
        filter = selected;
        refreshTabs();
        refresh();
    }

    private void renderTasks(List<Task> tasks) {
        listPanel.removeAll();
        activeRewards.clear();
        if (tasks.isEmpty()) {
            JPanel emptyWrap = new JPanel(new BorderLayout());
            emptyWrap.setOpaque(false);
            emptyWrap.setMaximumSize(new Dimension(780, 100));
            String message = switch (filter) {
                case DUE_SOON -> "No tasks due within the next hour.";
                case "active" -> "No active tasks. Create one on the right!";
                default -> "No " + filter + " tasks.";
            };
            JLabel empty = new JLabel(message);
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
            if (gm.canGoalAcceptTasks(g.getGoalId())) goalCombo.addItem(g.getName());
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
        row.setMaximumSize(new Dimension(764, 100));
        row.setPreferredSize(new Dimension(764, 100));
        row.setMinimumSize(new Dimension(600, 100));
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
        if (!t.getDescription().isEmpty()) name.setToolTipText(t.getDescription());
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

        if (t.getStatus() == TaskStatus.ACTIVE) {
            JLabel reward = new JLabel();
            reward.setFont(PixelAssets.FONT_9);
            reward.setBounds(112, 66, 275, 20);
            BufferedImage coin = PixelAssets.image("assets/items/coin.png");
            if (coin != null) reward.setIcon(new ImageIcon(PixelAssets.scaleNearest(coin, 16, 16)));
            activeRewards.put(reward, t);
            updateRewardLabel(reward, t, gm.getTaskManager().now());
            row.add(reward);

            JButton complete = PixelAssets.primaryButton("COMPLETE", 126, 40);
            complete.setBounds(624, 16, 126, 40);
            complete.setToolTipText("Complete " + t.getName());
            complete.addActionListener(e -> {
                LocalDateTime now = gm.getTaskManager().now();
                if (!t.isFailed() && !t.isExpired(now) && !t.rewardWait(now).isZero()) {
                    String[] options = {"Keep task open", "Finish now"};
                    int choice = JOptionPane.showOptionDialog(this, "Coins unlock 10 minutes after a task is created. "
                                    + "Finishing sooner earns no coins.", "Coins still locked",
                            JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
                    if (choice != 1) return;
                }
                ActionResult r = gm.completeTask(t.getTaskId(), gm.getTaskManager().now());
                if (onChange != null) onChange.run();
                if (r.success) showCompletionNotice(t, r);
                if (t.isFailed()) {
                    showFailed();
                } else {
                    refresh();
                    if (!r.success) JOptionPane.showMessageDialog(this, r.message, "Cannot complete task", JOptionPane.WARNING_MESSAGE);
                }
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
            if (t.isCompleted() && !t.isRewardEligible()) {
                JLabel early = new JLabel("FINISHED EARLY / NO COINS");
                early.setFont(PixelAssets.FONT_9);
                early.setForeground(PixelAssets.MIST);
                early.setBounds(112, 66, 275, 20);
                row.add(early);
            }
        }

        JButton edit = PixelAssets.managementButton("EDIT", false);
        edit.setBounds(600, 62, 64, 28);
        edit.setToolTipText("Edit " + t.getName());
        edit.addActionListener(e -> editTask(t));
        row.add(edit);

        JButton delete = PixelAssets.managementButton("DELETE", true);
        delete.setBounds(672, 62, 78, 28);
        delete.setToolTipText("Delete " + t.getName());
        delete.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Delete “" + t.getName() + "”?", "Delete task",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                gm.deleteTask(t.getTaskId());
                refreshAfterEdit();
            }
        });
        row.add(delete);
        return row;
    }

    private void showCompletionNotice(Task task, ActionResult result) {
        completionNotice.setForeground(result.coinsDelta > 0 ? PixelAssets.LIME : PixelAssets.ORANGE);
        if (result.coinsDelta > 0) {
            completionNotice.setText("Task complete. +" + result.coinsDelta + " coins.");
        } else {
            completionNotice.setText(task.isRewardEligible() ? "Daily coin limit reached. No coins earned." : result.message);
        }
    }

    private void editTask(Task task) {
        JTextField name = new JTextField(task.getName(), 30);
        JTextField description = new JTextField(task.getDescription(), 30);
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.add(new JLabel("Task name"));
        fields.add(name);
        fields.add(new JLabel("Description"));
        fields.add(description);

        LocalDateTime originalDeadline = task.getDeadline();
        ZoneId zone = ZoneId.systemDefault();
        LocalDateTime initialDeadline = originalDeadline == null ? defaultDeadline() : originalDeadline;
        JSpinner deadline = new JSpinner(new SpinnerDateModel(
                Date.from(initialDeadline.atZone(zone).toInstant()), null, null, java.util.Calendar.MINUTE));
        JSpinner.DateEditor deadlineEditor = new JSpinner.DateEditor(deadline, "dd-MM-yyyy hh:mm a");
        deadlineEditor.getFormat().setLenient(false);
        deadline.setEditor(deadlineEditor);
        if (!task.isCompleted()) {
            fields.add(new JLabel(task.isFailed()
                    ? "Deadline (choose a future time to reopen)" : "Deadline (day-month-year, time)"));
            fields.add(deadline);
        }

        while (JOptionPane.showConfirmDialog(this, fields, "Edit task",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                if (name.getText().isBlank()) throw new IllegalArgumentException("Task name is required.");
                boolean reschedule = false;
                LocalDateTime newDeadline = null;
                if (!task.isCompleted()) {
                    deadline.commitEdit();
                    newDeadline = ((Date) deadline.getValue()).toInstant().atZone(zone)
                            .toLocalDateTime().truncatedTo(ChronoUnit.MINUTES);
                    reschedule = !newDeadline.equals(initialDeadline.truncatedTo(ChronoUnit.MINUTES));
                    if (reschedule && !newDeadline.isAfter(gm.getTaskManager().now())) {
                        throw new IllegalArgumentException("Choose a deadline in the future.");
                    }
                }
                gm.processExpirations(gm.getTaskManager().now());
                gm.getTaskManager().editTask(task.getTaskId(), name.getText(), description.getText(), null);
                if (reschedule) gm.getTaskManager().rescheduleTask(task.getTaskId(), newDeadline);
                if (reschedule && "failed".equals(filter)) {
                    filter = "active";
                    refreshTabs();
                }
                refreshAfterEdit();
                return;
            } catch (java.text.ParseException exception) {
                JOptionPane.showMessageDialog(this, "Enter a deadline using day-month-year and a time.",
                        "Invalid deadline", JOptionPane.WARNING_MESSAGE);
            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(), "Cannot edit task", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void clearFailedTasks() {
        if (JOptionPane.showConfirmDialog(this, "Delete all failed tasks across all difficulties?",
                "Clear failed tasks", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            gm.clearFailedTasks();
            showFailed();
            if (onChange != null) onChange.run();
        }
    }

    private void refreshAfterEdit() {
        refresh();
        if (onChange != null) onChange.run();
    }

    private void createTask() {
        try {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                formMsg.setForeground(PixelAssets.ORANGE);
                formMsg.setText("Task name is required.");
                nameField.requestFocusInWindow();
                return;
            }
            LocalDateTime deadline;
            try {
                dateSpinner.commitEdit();
                timeSpinner.commitEdit();
                deadline = readDeadline();
            } catch (java.text.ParseException ex) {
                formMsg.setForeground(PixelAssets.ORANGE);
                formMsg.setText("Please pick a valid date and time.");
                return;
            }
            if (deadline.isBefore(LocalDateTime.now().minusMinutes(1))) {
                formMsg.setForeground(PixelAssets.ORANGE);
                formMsg.setText("Deadline is in the past. Pick a future time.");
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
            Task t = gm.getTaskManager().createTask(diff, name, "", deadline);
            if (goalId != null) {
                gm.attachTaskToGoal(t.getTaskId(), goalId);
            }
            nameField.setText("");
            setDeadline(defaultDeadline());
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
