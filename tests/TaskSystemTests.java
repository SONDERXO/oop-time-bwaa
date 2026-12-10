import java.awt.Component;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class TaskSystemTests {
    private static int passed = 0;
    private static int failed = 0;

    private static void ok(boolean cond, String name) {
        if (cond) { passed++; System.out.println("PASS: " + name); }
        else { failed++; System.out.println("FAIL: " + name); }
    }
    private static void eq(int expected, int actual, String name) { ok(expected == actual, name + " (expected=" + expected + " actual=" + actual + ")"); }
    private static void eq(String expected, String actual, String name) { ok((expected == null ? actual == null : expected.equals(actual)), name + " (expected=" + expected + " actual=" + actual + ")"); }

    public static void main(String[] args) throws Exception {
        java.time.LocalDateTime future = java.time.LocalDateTime.now().plusDays(1);
        java.time.LocalDateTime past = java.time.LocalDateTime.now().minusHours(1);

        tasks.EasyTask e = new tasks.EasyTask("e","", future, null);
        eq("easy", e.getDifficulty(), "easy difficulty");
        eq(10, e.coinReward(), "easy coins");
        eq(5, e.happinessReward(), "easy happy");
        eq(8, e.happinessPenalty(), "easy penalty");

        tasks.MediumTask m = new tasks.MediumTask("m","", future, null);
        eq("medium", m.getDifficulty(), "medium difficulty");
        eq(25, m.coinReward(), "medium coins");
        eq(10, m.happinessReward(), "medium happy");
        eq(12, m.happinessPenalty(), "medium penalty");

        tasks.HardTask h = new tasks.HardTask("h","", future, null);
        eq("hard", h.getDifficulty(), "hard difficulty");
        eq(50, h.coinReward(), "hard coins");
        eq(15, h.happinessReward(), "hard happy");
        eq(18, h.happinessPenalty(), "hard penalty");

        tasks.TaskManager tm = new tasks.TaskManager();
        tasks.Task t1 = tm.createTask("easy", "Task 1", "desc", future);
        eq("Task 1", tm.getTask(t1.getTaskId()).getName(), "create/get");
        tm.editTask(t1.getTaskId(), "Renamed", "new", null);
        eq("Renamed", t1.getName(), "edit");
        boolean deleted = tm.deleteTask(t1.getTaskId());
        ok(deleted && tm.getTask(t1.getTaskId()) == null, "delete");

        boolean badName = false; try { tm.createTask("easy", "", "d", future); } catch (Exception ex) { badName = true; }
        ok(badName, "reject empty name");
        boolean badDl = false; try { tm.createTask("easy", "Name", "d", null); } catch (Exception ex) { badDl = true; }
        ok(badDl, "reject null deadline");

        tasks.TaskManager tm2 = new tasks.TaskManager();
        tasks.Task active = tm2.createTask("easy", "A", "d", future);
        tasks.Task done = tm2.createTask("easy", "B", "d", future);
        done.markCompleted(java.time.LocalDateTime.now());
        tasks.Task exp = tm2.createTask("easy", "C", "d", future);
        exp.setDeadline(past);
        java.util.List<tasks.Task> newly = tm2.checkExpirations(java.time.LocalDateTime.now());
        ok(newly.size() == 1 && newly.get(0).getTaskId().equals(exp.getTaskId()), "expiration marks failed");
        eq(1, tm2.filterByStatus("active").size(), "filter active");
        eq(1, tm2.filterByStatus("completed").size(), "filter completed");
        eq(1, tm2.filterByStatus("failed").size(), "filter failed");
        SwingUtilities.invokeAndWait(TaskSystemTests::verifyTypedDeadline);
        verifyDueSoon();

        core.PlaceholderPlayer player = new core.PlaceholderPlayer();
        core.PlaceholderPet pet = new core.PlaceholderPet();
        core.GameManager gm = new core.GameManager(new tasks.TaskManager(), player, pet, new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        tasks.TaskManager tm3 = gm.getTaskManager();
        tasks.Task te = tm3.createTask("easy", "e", "", future);
        tasks.Task tmTask = tm3.createTask("medium", "m", "", future);
        tasks.Task th = tm3.createTask("hard", "h", "", future);
        core.ActionResult r1 = gm.completeTask(te.getTaskId());
        core.ActionResult r2 = gm.completeTask(tmTask.getTaskId());
        core.ActionResult r3 = gm.completeTask(th.getTaskId());
        ok(r1.success && r2.success && r3.success, "complete easy/medium/hard");
        eq(85, player.getCoins(), "coins sum 10+25+50");
        eq(100, pet.getHappiness(), "happiness capped at 100");

        tasks.TaskManager tm4 = new tasks.TaskManager();
        core.PlaceholderPlayer p4 = new core.PlaceholderPlayer();
        core.PlaceholderPet pet4 = new core.PlaceholderPet();
        core.GameManager gm4 = new core.GameManager(tm4, p4, pet4, new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        tasks.Task notExpired = tm4.createTask("easy", "ok", "", future);
        core.ActionResult rf = gm4.failTask(notExpired.getTaskId());
        ok(!rf.success, "cannot fail active non-expired");
        tasks.Task late = tm4.createTask("easy", "late", "", future);
        late.setDeadline(past);
        core.ActionResult fr1 = gm4.failTask(late.getTaskId());
        ok(fr1.success, "fail expired task");
        eq(92, pet4.getHappiness(), "penalty applied once");
        core.ActionResult fr2 = gm4.failTask(late.getTaskId());
        ok(fr2.success && fr2.message.toLowerCase().contains("no repeated penalty"), "no repeated penalty");
        eq(92, pet4.getHappiness(), "happiness unchanged after repeat fail");
        gm4.getTaskManager().rescheduleTask(late.getTaskId(), future);
        eq("active", late.getStatus().name().toLowerCase(), "reopened task active");
        late.setDeadline(past);
        core.ActionResult fr3 = gm4.failTask(late.getTaskId());
        ok(fr3.success, "fail after reopen+expire");
        eq(92, pet4.getHappiness(), "no repeated penalty after reopen");

        tasks.TaskManager tm5 = new tasks.TaskManager();
        core.PlaceholderPlayer p5b = new core.PlaceholderPlayer();
        core.PlaceholderPet pet5b = new core.PlaceholderPet();
        core.GameManager gm5b = new core.GameManager(tm5, p5b, pet5b, new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        tasks.Task lateComplete = tm5.createTask("hard", "lateComplete", "", future);
        lateComplete.setDeadline(past);
        core.ActionResult lateRes = gm5b.completeTask(lateComplete.getTaskId());
        ok(!lateRes.success, "cannot complete after deadline");
        eq(0, p5b.getCoins(), "no coins after late complete");
        eq(100, pet5b.getHappiness(), "no happiness gain after late complete");
        eq("failed", lateComplete.getStatus().name().toLowerCase(), "late complete becomes failed");

        core.PlaceholderPlayer p6 = new core.PlaceholderPlayer();
        core.PlaceholderPet pet6 = new core.PlaceholderPet(); pet6.setHappiness(0);
        core.GameManager gm6 = new core.GameManager(new tasks.TaskManager(), p6, pet6, new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        goals.Goal goal = new goals.Goal("Prepare for OOP Final Examination", "");
        gm6.addGoal(goal);
        String[] diffs = {"easy","medium","medium","hard","medium"};
        String[] names = {"Review classes and objects","Study inheritance","Practice polymorphism","Create a practice program","Complete a mock examination"};
        int totalDelta = 0;
        for (int i=0;i<diffs.length;i++) {
            tasks.Task gt = gm6.getTaskManager().createTask(diffs[i], names[i], "", future, goal.getGoalId());
            goal.addTask(gt.getTaskId());
            core.ActionResult gr = gm6.completeTask(gt.getTaskId());
            ok(gr.success, "goal task complete " + i);
            totalDelta += gr.coinsDelta;
        }
        eq(185, totalDelta, "goal total includes +50 bonus once");
        eq(185, p6.getCoins(), "player coins 185");
        eq(70, pet6.getHappiness(), "happiness includes +20 goal bonus (5+10+10+15+10+20)");
        ok(goal.isBonusClaimed(), "goal bonus claimed");
        ok(!goal.claimBonus(), "bonus only once");

        System.out.println("---");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        if (failed > 0) System.exit(1);
    }

    private static void verifyTypedDeadline() {
        core.GameManager game = new core.GameManager();
        ui.TasksPanel panel = new ui.TasksPanel(game, () -> {});
        JPanel form = Arrays.stream(panel.getComponents())
                .filter(JPanel.class::isInstance)
                .map(JPanel.class::cast)
                .findFirst().orElseThrow();
        Component[] fields = form.getComponents();
        JTextField name = Arrays.stream(fields).filter(JTextField.class::isInstance)
                .map(JTextField.class::cast).findFirst().orElseThrow();
        JSpinner[] spinners = Arrays.stream(fields).filter(JSpinner.class::isInstance)
                .map(JSpinner.class::cast).toArray(JSpinner[]::new);
        JButton create = Arrays.stream(fields).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(button -> "CREATE TASK".equals(button.getText())).findFirst().orElseThrow();

        LocalDateTime deadline = LocalDateTime.now().plusDays(2).toLocalDate().atTime(9, 17);
        name.setText("Typed deadline");
        ((JSpinner.DateEditor) spinners[0].getEditor()).getTextField().setText(deadline.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
        ((JSpinner.DateEditor) spinners[1].getEditor()).getTextField().setText(deadline.format(DateTimeFormatter.ofPattern("hh:mm a")));
        create.doClick(0);

        tasks.Task task = game.getTaskManager().listTasks().get(0);
        ok(deadline.equals(task.getDeadline()), "task form saves the typed date and time");
        ok(game.processExpirations(deadline.minusSeconds(1)).isEmpty(), "task is active before the typed deadline");
        game.processExpirations(deadline.plusSeconds(1));
        ok(game.getTaskManager().filterByStatus("failed").contains(task), "easy task appears in Failed after the typed deadline");
    }

    private static void verifyDueSoon() {
        tasks.TaskManager manager = new tasks.TaskManager();
        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 10, 0);
        tasks.Task atCutoff = manager.createTask("hard", "At cutoff", "", now.plusHours(1));
        tasks.Task next = manager.createTask("medium", "Next due", "", now.plusMinutes(5));
        tasks.Task later = manager.createTask("easy", "After cutoff", "", now.plusHours(1).plusSeconds(1));
        manager.createTask("easy", "Past due", "", now.minusSeconds(1));
        manager.createTask("easy", "Already finished", "", now.plusMinutes(10)).markCompleted(now);
        manager.createTask("easy", "Already failed", "", now.plusMinutes(15)).markFailed();

        ok(manager.listDueSoon(now).equals(List.of(next, atCutoff)),
                "due soon includes only active tasks within one hour, in deadline order");
        ok(manager.listDueSoon(now.plusMinutes(6)).equals(List.of(atCutoff, later)),
                "due soon updates when deadlines enter or leave the one-hour window");
    }
}
