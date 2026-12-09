package storage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import core.GameManager;
import core.Pet;
import core.Player;
import core.Scientist;
import goals.Goal;
import inventory.Inventory;
import tasks.Task;
import tasks.TaskStatus;

public class SaveManager {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public static void save(GameManager gm, File file) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        Properties p = new Properties();
        Player player = (gm.getPlayer() instanceof Player) ? (Player) gm.getPlayer() : null;
        Pet pet = (gm.getPet() instanceof Pet) ? (Pet) gm.getPet() : null;
        Scientist sci = (gm.getScientist() instanceof Scientist) ? (Scientist) gm.getScientist() : null;
        Inventory inv = (gm.getInventory() instanceof Inventory) ? (Inventory) gm.getInventory() : null;

        p.setProperty("coins", String.valueOf(player == null ? 0 : player.getCoins()));
        p.setProperty("happiness", String.valueOf(pet == null ? 100 : pet.getHappiness()));
        p.setProperty("scientistMessage", sci == null ? "" : sci.getLastMessage());

        if (inv != null) {
            p.setProperty("activeProtectionId", nullToEmpty(inv.getActiveProtectionId()));
            p.setProperty("equippedHat", nullToEmpty(inv.getEquippedHat()));
            p.setProperty("equippedGlasses", nullToEmpty(inv.getEquippedGlasses()));
            p.setProperty("equippedDecor", nullToEmpty(inv.getEquippedDecor()));
            // owned counts
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String,Integer> e : inv.getOwnedCountsSnapshot().entrySet()) {
                if (sb.length() > 0) sb.append(";");
                sb.append(escape(e.getKey())).append("=").append(e.getValue());
            }
            p.setProperty("owned", sb.toString());
        }

        // tasks
        List<Task> tasks = gm.getTaskManager().listTasks();
        p.setProperty("task.count", String.valueOf(tasks.size()));
        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            String prefix = "task." + i + ".";
            p.setProperty(prefix + "id", t.getTaskId());
            p.setProperty(prefix + "name", nullToEmpty(t.getName()));
            p.setProperty(prefix + "desc", nullToEmpty(t.getDescription()));
            p.setProperty(prefix + "deadline", t.getDeadline() == null ? "" : t.getDeadline().format(FMT));
            p.setProperty(prefix + "goalId", nullToEmpty(t.getGoalId()));
            p.setProperty(prefix + "difficulty", t.getDifficulty());
            p.setProperty(prefix + "status", t.getStatus().name());
            p.setProperty(prefix + "rewardClaimed", String.valueOf(t.isRewardClaimed()));
            p.setProperty(prefix + "penaltyApplied", String.valueOf(t.isPenaltyApplied()));
        }

        // goals
        List<Goal> goals = gm.listGoals();
        p.setProperty("goal.count", String.valueOf(goals.size()));
        for (int i = 0; i < goals.size(); i++) {
            Goal g = goals.get(i);
            String prefix = "goal." + i + ".";
            p.setProperty(prefix + "id", g.getGoalId());
            p.setProperty(prefix + "name", nullToEmpty(g.getName()));
            p.setProperty(prefix + "desc", nullToEmpty(g.getDescription()));
            p.setProperty(prefix + "bonusClaimed", String.valueOf(g.isBonusClaimed()));
            // task ids
            StringBuilder sb = new StringBuilder();
            for (String tid : g.getTaskIds()) {
                if (sb.length() > 0) sb.append(";");
                sb.append(escape(tid));
            }
            p.setProperty(prefix + "taskIds", sb.toString());
        }

        OutputStream os = null;
        try {
            os = new FileOutputStream(file);
            p.store(os, "Task or Trouble save");
        } finally {
            if (os != null) try { os.close(); } catch (IOException ignored) {}
        }
    }

    public static void load(GameManager gm, File file) throws IOException {
        if (!file.exists()) return;
        Properties p = new Properties();
        InputStream is = null;
        try {
            is = new FileInputStream(file);
            p.load(is);
        } finally {
            if (is != null) try { is.close(); } catch (IOException ignored) {}
        }

        Player player = (gm.getPlayer() instanceof Player) ? (Player) gm.getPlayer() : null;
        Pet pet = (gm.getPet() instanceof Pet) ? (Pet) gm.getPet() : null;
        Scientist sci = (gm.getScientist() instanceof Scientist) ? (Scientist) gm.getScientist() : null;
        Inventory inv = (gm.getInventory() instanceof Inventory) ? (Inventory) gm.getInventory() : null;

        if (player != null) player.setCoins(parseInt(p.getProperty("coins"), 0));
        if (pet != null) pet.setHappiness(parseInt(p.getProperty("happiness"), 100));
        if (sci != null && p.getProperty("scientistMessage") != null && !p.getProperty("scientistMessage").trim().isEmpty()) sci.setLastMessage(p.getProperty("scientistMessage"));

        if (inv != null) {
            inv.setActiveProtectionId(emptyToNull(p.getProperty("activeProtectionId")));
            inv.setEquippedHat(emptyToNull(p.getProperty("equippedHat")));
            inv.setEquippedGlasses(emptyToNull(p.getProperty("equippedGlasses")));
            inv.setEquippedDecor(emptyToNull(p.getProperty("equippedDecor")));
            Map<String,Integer> owned = new LinkedHashMap<String,Integer>();
            String ownedStr = p.getProperty("owned", "");
            if (!ownedStr.trim().isEmpty()) {
                String[] parts = ownedStr.split(";");
                for (int i = 0; i < parts.length; i++) {
                    String part = parts[i];
                    int eq = part.indexOf('=');
                    if (eq > 0) {
                        String k = unescape(part.substring(0, eq));
                        int v = parseInt(part.substring(eq+1), 0);
                        if (v > 0) owned.put(k, Integer.valueOf(v));
                    }
                }
            }
            inv.setOwnedCounts(owned);
        }

        // clear existing tasks/goals then load
        // easiest to rebuild managers/lists; but GameManager holds TaskManager with no clear. We'll use reflection-free approach: delete all.
        for (Task t : new ArrayList<Task>(gm.getTaskManager().listTasks())) {
            gm.getTaskManager().deleteTask(t.getTaskId());
        }
        gm.clearGoals();

        // load tasks - we need to preserve ids/status; Task has no setters for those, so we reconstruct via subclass and then force fields using a helper.
        int tcount = parseInt(p.getProperty("task.count"), 0);
        Map<String, Task> byId = new LinkedHashMap<String, Task>();
        for (int i = 0; i < tcount; i++) {
            String prefix = "task." + i + ".";
            String name = p.getProperty(prefix + "name", "Task");
            String desc = p.getProperty(prefix + "desc", "");
            String dlStr = p.getProperty(prefix + "deadline", "");
            LocalDateTime dl = null;
            try { if (dlStr != null && !dlStr.isEmpty()) dl = LocalDateTime.parse(dlStr, FMT); } catch (Exception ignored) {}
            String goalId = emptyToNull(p.getProperty(prefix + "goalId"));
            String diff = p.getProperty(prefix + "difficulty", "easy");
            Task t = createTaskByDiff(diff, name, desc, dl == null ? LocalDateTime.now().plusDays(1) : dl, goalId);
            // force internal fields
            forceTaskState(t, p.getProperty(prefix + "id"), dl, p.getProperty(prefix + "status"), "true".equals(p.getProperty(prefix+"rewardClaimed")), "true".equals(p.getProperty(prefix+"penaltyApplied")), goalId, desc);
            gm.getTaskManager().addExistingTask(t);
            byId.put(t.getTaskId(), t);
        }

        int gcount = parseInt(p.getProperty("goal.count"), 0);
        for (int i = 0; i < gcount; i++) {
            String prefix = "goal." + i + ".";
            Goal g = new Goal(p.getProperty(prefix + "name", "Goal"), p.getProperty(prefix + "desc", ""));
            forceGoalState(g, p.getProperty(prefix + "id"), "true".equals(p.getProperty(prefix+"bonusClaimed")), p.getProperty(prefix+"taskIds", ""));
            gm.addGoal(g);
        }
    }

    private static Task createTaskByDiff(String diff, String name, String desc, LocalDateTime dl, String goalId) {
        String d = diff == null ? "easy" : diff.toLowerCase();
        if ("hard".equals(d)) return new tasks.HardTask(name, desc, dl, goalId);
        if ("medium".equals(d)) return new tasks.MediumTask(name, desc, dl, goalId);
        return new tasks.EasyTask(name, desc, dl, goalId);
    }

    private static void forceTaskState(Task t, String id, LocalDateTime deadline, String status, boolean rewardClaimed, boolean penaltyApplied, String goalId, String desc) {
        try {
            setField(t, "taskId", id);
            setField(t, "deadline", deadline);
            setField(t, "description", desc == null ? "" : desc);
            setField(t, "goalId", goalId);
            setField(t, "rewardClaimed", Boolean.valueOf(rewardClaimed));
            setField(t, "penaltyApplied", Boolean.valueOf(penaltyApplied));
            // status
            boolean completed = "COMPLETED".equals(status);
            boolean failed = "FAILED".equals(status);
            setField(t, "completed", Boolean.valueOf(completed));
            setField(t, "failed", Boolean.valueOf(failed));
        } catch (Exception ignored) {
            // if reflection fails, best-effort: at least task exists
        }
    }

    private static void forceGoalState(Goal g, String id, boolean bonusClaimed, String taskIdsStr) {
        try {
            setField(g, "goalId", id);
            setField(g, "bonusClaimed", Boolean.valueOf(bonusClaimed));
            if (taskIdsStr != null && !taskIdsStr.trim().isEmpty()) {
                String[] parts = taskIdsStr.split(";");
                for (int i = 0; i < parts.length; i++) {
                    String tid = unescape(parts[i]);
                    if (tid != null && tid.trim().length() > 0) g.addTask(tid.trim());
                }
            }
        } catch (Exception ignored) {}
    }

    private static void setField(Object obj, String field, Object value) throws Exception {
        Class<?> c = obj.getClass();
        while (c != null) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(field);
                f.setAccessible(true);
                f.set(obj, value);
                return;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }
    private static String emptyToNull(String s) { return (s == null || s.trim().isEmpty()) ? null : s; }
    private static int parseInt(String s, int def) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; } }
    private static String escape(String s) { return s == null ? "" : s.replace("\\","\\\\").replace(";","\\;").replace("=","\\="); }
    private static String unescape(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder();
        boolean esc = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (esc) { out.append(ch); esc = false; }
            else if (ch == '\\') { esc = true; }
            else out.append(ch);
        }
        return out.toString();
    }
}
