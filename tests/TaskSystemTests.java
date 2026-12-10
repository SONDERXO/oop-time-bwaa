import java.awt.Component;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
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
        verifyFailedNoticeFade();
        verifyDueSoon();
        verifyTaskRemoval();

        core.PlaceholderPlayer player = new core.PlaceholderPlayer();
        core.PlaceholderPet pet = new core.PlaceholderPet();
        core.GameManager gm = new core.GameManager(new tasks.TaskManager(), player, pet, new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        tasks.TaskManager tm3 = gm.getTaskManager();
        tasks.Task te = tm3.createTask("easy", "e", "", future);
        tasks.Task tmTask = tm3.createTask("medium", "m", "", future);
        tasks.Task th = tm3.createTask("hard", "h", "", future);
        java.time.LocalDateTime matureAt = java.time.LocalDateTime.now().plusMinutes(11);
        core.ActionResult r1 = gm.completeTask(te.getTaskId(), matureAt);
        core.ActionResult r2 = gm.completeTask(tmTask.getTaskId(), matureAt);
        core.ActionResult r3 = gm.completeTask(th.getTaskId(), matureAt);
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
        eq(82, pet5b.getHappiness(), "late completion applies the hard-task penalty immediately");
        eq("failed", lateComplete.getStatus().name().toLowerCase(), "late complete becomes failed");
        ok(lateComplete.isPenaltyApplied() && gm5b.processExpirations(LocalDateTime.now()).isEmpty(),
                "periodic expiration check does not penalize a late completion again");

        core.PlaceholderPlayer p6 = new core.PlaceholderPlayer();
        core.PlaceholderPet pet6 = new core.PlaceholderPet(); pet6.setHappiness(0);
        core.GameManager gm6 = new core.GameManager(new tasks.TaskManager(), p6, pet6, new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        goals.Goal goal = new goals.Goal("Prepare for OOP Final Examination", "");
        gm6.addGoal(goal);
        String[] diffs = {"easy","medium","medium","hard","medium"};
        String[] names = {"Review classes and objects","Study inheritance","Practice polymorphism","Create a practice program","Complete a mock examination"};
        int totalDelta = 0;
        java.time.LocalDateTime goalMatureAt = java.time.LocalDateTime.now().plusMinutes(11);
        for (int i=0;i<diffs.length;i++) {
            tasks.Task gt = gm6.getTaskManager().createTask(diffs[i], names[i], "", future, goal.getGoalId());
            goal.addTask(gt.getTaskId());
            core.ActionResult gr = gm6.completeTask(gt.getTaskId(), goalMatureAt);
            ok(gr.success, "goal task complete " + i);
            totalDelta += gr.coinsDelta;
        }
        eq(185, totalDelta, "goal total includes +50 bonus once");
        eq(185, p6.getCoins(), "player coins 185");
        eq(70, pet6.getHappiness(), "happiness includes +20 goal bonus (5+10+10+15+10+20)");
        ok(goal.isBonusClaimed(), "goal bonus claimed");
        ok(!goal.claimBonus(), "bonus only once");

        verifyAntiFarmRules();

        System.out.println("---");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        if (failed > 0) System.exit(1);
    }

    private static void verifyAntiFarmRules() {
        java.time.LocalDateTime day = java.time.LocalDateTime.of(2026, 12, 10, 9, 0);
        java.time.LocalDateTime matureAt = day.plusMinutes(11);

        // Instant completion: the task completes, but no coins are paid.
        tasks.TaskManager tmFast = new tasks.TaskManager();
        core.PlaceholderPlayer pFast = new core.PlaceholderPlayer();
        core.GameManager gmFast = new core.GameManager(tmFast, pFast, new core.PlaceholderPet(),
                new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        tasks.Task fast = tmFast.createTask("hard", "Instant", "", day.plusDays(1));
        core.ActionResult fastRes = gmFast.completeTask(fast.getTaskId(), fast.getCreatedAt());
        ok(fastRes.success, "instant completion still marks the task complete");
        eq(0, fastRes.coinsDelta, "instant completion awards no coins");
        eq(0, pFast.getCoins(), "instant completion leaves the player at zero coins");
        ok(fast.getStatus() == tasks.TaskStatus.COMPLETED, "instant task is completed");
        ok(!fast.isRewardEligible() && fastRes.message.contains("No coins"), "early completion explains the missing coins");

        // A mature task pays exactly once.
        tasks.TaskManager tmMature = new tasks.TaskManager(() -> day);
        core.PlaceholderPlayer pMature = new core.PlaceholderPlayer();
        core.GameManager gmMature = new core.GameManager(tmMature, pMature, new core.PlaceholderPet(),
                new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        tasks.Task mature = tmMature.createTask("easy", "Mature", "", day.plusDays(1));
        LocalDateTime unlock = day.plus(tasks.Task.MIN_REWARD_AGE);
        ok(!mature.rewardWait(unlock.minusSeconds(1)).isZero(), "reward stays locked before ten minutes");
        ok(mature.rewardWait(unlock).isZero(), "reward countdown reaches zero at ten minutes");
        eq(10, gmMature.completeTask(mature.getTaskId(), unlock).coinsDelta, "task pays at the exact ten-minute mark");
        ok(!gmMature.completeTask(mature.getTaskId(), matureAt).success, "completed task cannot be farmed again");
        eq(10, pMature.getCoins(), "task reward is paid only once");

        // Daily cap applies across tasks and goals.
        tasks.TaskManager tmCap = new tasks.TaskManager(() -> day);
        core.PlaceholderPlayer pCap = new core.PlaceholderPlayer();
        core.GameManager gmCap = new core.GameManager(tmCap, pCap, new core.PlaceholderPet(),
                new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        for (int i = 0; i < 5; i++) tmCap.createTask("hard", "Cap " + i, "", day.plusDays(1));
        int capTotal = 0;
        for (tasks.Task capped : tmCap.listTasks()) {
            capTotal += gmCap.completeTask(capped.getTaskId(), matureAt).coinsDelta;
        }
        eq(core.GameManager.DAILY_COIN_CAP, capTotal, "daily coin cap limits total income");
        eq(core.GameManager.DAILY_COIN_CAP, pCap.getCoins(), "daily coin cap limits player coins");
        tasks.Task nextDay = tmCap.createTask("easy", "Next day", "", day.plusDays(3));
        eq(10, gmCap.completeTask(nextDay.getTaskId(), day.plusDays(1).plusHours(1)).coinsDelta,
                "daily coin cap resets on a new day");

        // A goal needs at least two mature tasks before it pays a bonus.
        tasks.TaskManager tmSolo = new tasks.TaskManager(() -> day);
        core.PlaceholderPlayer pSolo = new core.PlaceholderPlayer();
        core.GameManager gmSolo = new core.GameManager(tmSolo, pSolo, new core.PlaceholderPet(),
                new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        goals.Goal solo = new goals.Goal("Solo goal", "");
        gmSolo.addGoal(solo);
        tasks.Task only = tmSolo.createTask("easy", "Only task", "", day.plusDays(1));
        gmSolo.attachTaskToGoal(only.getTaskId(), solo.getGoalId());
        eq(10, gmSolo.completeTask(only.getTaskId(), matureAt).coinsDelta, "one-task goal pays only the task reward");
        ok(!solo.isBonusClaimed(), "one-task goal does not award the bonus");

        // A task cannot join a second goal.
        tasks.TaskManager tmAttach = new tasks.TaskManager(() -> day);
        core.PlaceholderPlayer pAttach = new core.PlaceholderPlayer();
        core.GameManager gmAttach = new core.GameManager(tmAttach, pAttach, new core.PlaceholderPet(),
                new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        goals.Goal first = new goals.Goal("First", "");
        goals.Goal second = new goals.Goal("Second", "");
        gmAttach.addGoal(first);
        gmAttach.addGoal(second);
        tasks.Task shared = tmAttach.createTask("easy", "Shared", "", day.plusDays(1));
        gmAttach.attachTaskToGoal(shared.getTaskId(), first.getGoalId());
        boolean crossRejected = false;
        try { gmAttach.attachTaskToGoal(shared.getTaskId(), second.getGoalId()); }
        catch (IllegalStateException ex) { crossRejected = true; }
        ok(crossRejected, "a task cannot join a second goal");
        tasks.Task expired = tmAttach.createTask("easy", "Expired", "", day.minusMinutes(1));
        boolean expiredRejected = false;
        try { gmAttach.attachTaskToGoal(expired.getTaskId(), second.getGoalId()); }
        catch (IllegalStateException ex) { expiredRejected = true; }
        ok(expiredRejected, "an expired task cannot join a goal");

        // Goal completion uses the goal's recorded task IDs, not each task's current goal pointer.
        tasks.TaskManager tmIds = new tasks.TaskManager(() -> day);
        core.PlaceholderPlayer pIds = new core.PlaceholderPlayer();
        core.GameManager gmIds = new core.GameManager(tmIds, pIds, new core.PlaceholderPet(),
                new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        goals.Goal goalA = new goals.Goal("Goal A", "");
        goals.Goal goalB = new goals.Goal("Goal B", "");
        gmIds.addGoal(goalA);
        gmIds.addGoal(goalB);
        tasks.Task a1 = tmIds.createTask("easy", "A1", "", day.plusDays(1));
        tasks.Task a2 = tmIds.createTask("easy", "A2", "", day.plusDays(1));
        gmIds.attachTaskToGoal(a1.getTaskId(), goalA.getGoalId());
        gmIds.attachTaskToGoal(a2.getTaskId(), goalA.getGoalId());
        a2.setGoalId(goalB.getGoalId());
        goalB.addTask(a2.getTaskId());
        core.ActionResult a1Res = gmIds.completeTask(a1.getTaskId(), matureAt);
        ok(!goalA.isBonusClaimed(), "goal stays incomplete when a recorded task was moved away");
        eq(10, a1Res.coinsDelta, "moving a task away does not trigger a premature goal bonus");
    }

    private static void verifyTypedDeadline() {
        core.GameManager game = new core.GameManager();
        ui.TasksPanel panel = new ui.TasksPanel(game, () -> {});
        ui.TopBar topBar = new ui.TopBar(game);
        topBar.setFailedNoticeAction(panel::showFailed);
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
        topBar.refresh();
        JButton failedNotice = Arrays.stream(topBar.getComponents())
                .filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(button -> "FAILED (1)".equals(button.getText())).findFirst().orElseThrow();
        ok(failedNotice.isVisible(), "expired tasks are indicated in the top bar");
        failedNotice.doClick(0);
        javax.swing.JScrollPane scroll = Arrays.stream(panel.getComponents())
                .filter(javax.swing.JScrollPane.class::isInstance).map(javax.swing.JScrollPane.class::cast)
                .findFirst().orElseThrow();
        JPanel rows = (JPanel) scroll.getViewport().getView();
        JPanel row = (JPanel) rows.getComponent(0);
        ok(Arrays.stream(row.getComponents()).anyMatch(component -> component instanceof javax.swing.JLabel label
                && "Typed deadline".equals(label.getText())), "failed notice opens the failed task list");
    }

    private static void verifyFailedNoticeFade() throws Exception {
        CountDownLatch hidden = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            core.GameManager game = new core.GameManager();
            LocalDateTime now = LocalDateTime.now();
            game.getTaskManager().createTask("easy", "Previously failed", "", now.minusMinutes(1));
            game.processExpirations(now);
            ui.TopBar topBar = new ui.TopBar(game);
            JButton notice = Arrays.stream(topBar.getComponents())
                    .filter(JButton.class::isInstance).map(JButton.class::cast)
                    .filter(button -> "View tasks that missed their deadline".equals(button.getToolTipText()))
                    .findFirst().orElseThrow();
            ok(!notice.isVisible(), "previously failed tasks do not show a popup when opening the game");
            notice.addComponentListener(new ComponentAdapter() {
                @Override public void componentHidden(ComponentEvent event) {
                    topBar.refresh();
                    ok(!notice.isVisible(), "refreshing after the fade does not show the same failure again");
                    hidden.countDown();
                }
            });
            game.getTaskManager().createTask("easy", "New failure", "", now.minusSeconds(1));
            game.processExpirations(now);
            topBar.refresh();
            ok(notice.isVisible() && "FAILED (1)".equals(notice.getText()),
                    "popup counts newly failed tasks");
        });
        ok(hidden.await(7, TimeUnit.SECONDS), "failed task popup hides automatically");
    }

    private static void verifyTaskRemoval() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 10, 0);
        tasks.TaskManager manager = new tasks.TaskManager(() -> now);
        core.PlaceholderPet pet = new core.PlaceholderPet();
        core.GameManager game = new core.GameManager(manager, new core.PlaceholderPlayer(), pet,
                new core.PlaceholderScientist(), new core.PlaceholderInventory(), new core.PlaceholderVisualSystem());
        goals.Goal goal = new goals.Goal("Project", "");
        game.addGoal(goal);
        tasks.Task active = manager.createTask("easy", "Active", "", now.plusHours(1));
        tasks.Task complete = manager.createTask("medium", "Complete", "", now.plusHours(1));
        game.attachTaskToGoal(active.getTaskId(), goal.getGoalId());
        game.attachTaskToGoal(complete.getTaskId(), goal.getGoalId());
        complete.markCompleted(now);
        for (String difficulty : List.of("easy", "medium", "hard")) {
            tasks.Task expired = manager.createTask(difficulty, "Expired " + difficulty, "", now.plusHours(1));
            game.attachTaskToGoal(expired.getTaskId(), goal.getGoalId());
            expired.setDeadline(now.minusSeconds(1));
        }

        eq(3, game.clearFailedTasks(), "clear failed removes failed tasks in all difficulties");
        eq(62, pet.getHappiness(), "clear failed applies any outstanding penalties first");
        ok(manager.listTasks().equals(List.of(active, complete)), "clear failed keeps active and completed tasks");
        ok(goal.getTaskIds().equals(List.of(active.getTaskId(), complete.getTaskId())),
                "clear failed removes deleted tasks from their goal");
        eq(0, game.clearFailedTasks(), "clear failed can be repeated without removing anything else");
        eq(62, pet.getHappiness(), "clear failed does not repeat penalties");
        ok(game.deleteTask(active.getTaskId()) && goal.getTaskIds().equals(List.of(complete.getTaskId())),
                "deleting one task also removes its goal link");
        game.removeGoal(goal.getGoalId());
        ok(complete.getGoalId() == null && manager.getTask(complete.getTaskId()) == complete,
                "deleting a goal keeps its tasks");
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
