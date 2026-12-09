package storage;

import static storage.SaveManager.fields;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Imports the properties file used by earlier Swing builds. */
final class LegacySave {
    private LegacySave() {}

    static Map<String, Object> read(Path path) throws IOException {
        Properties saved = new Properties();
        try (var input = Files.newInputStream(path)) {
            saved.load(input);
        }
        List<Map<String, Object>> tasks = new ArrayList<>();
        int taskCount = count(saved, "task.count");
        for (int index = 0; index < taskCount; index++) {
            String key = "task." + index + ".";
            tasks.add(fields("id", saved.getProperty(key + "id"), "name", saved.getProperty(key + "name"),
                    "description", saved.getProperty(key + "desc", ""), "deadline", nullable(saved, key + "deadline"),
                    "goalId", nullable(saved, key + "goalId"), "difficulty", saved.getProperty(key + "difficulty"),
                    "status", saved.getProperty(key + "status"), "rewardClaimed", flag(saved, key + "rewardClaimed"),
                    "penaltyApplied", flag(saved, key + "penaltyApplied")));
        }
        List<Map<String, Object>> goals = new ArrayList<>();
        int goalCount = count(saved, "goal.count");
        for (int index = 0; index < goalCount; index++) {
            String key = "goal." + index + ".";
            String ids = nullable(saved, key + "taskIds");
            goals.add(fields("id", saved.getProperty(key + "id"), "name", saved.getProperty(key + "name"),
                    "description", saved.getProperty(key + "desc", ""), "taskIds", ids == null ? List.of() : List.of(ids.split(";")),
                    "bonusClaimed", flag(saved, key + "bonusClaimed")));
        }
        List<Map<String, Object>> inventory = new ArrayList<>();
        String owned = nullable(saved, "owned");
        if (owned != null) {
            for (String entry : owned.split(";")) {
                String[] parts = entry.split("=", 2);
                if (parts.length != 2) throw new IllegalArgumentException("Invalid legacy inventory item.");
                inventory.add(fields("id", parts[0], "quantity", Integer.parseInt(parts[1])));
            }
        }
        return fields("version", SaveManager.VERSION, "coins", Integer.parseInt(saved.getProperty("coins")),
                "happiness", Integer.parseInt(saved.getProperty("happiness")), "tasks", tasks, "goals", goals,
                "scientistMessage", nullable(saved, "scientistMessage"), "inventory", inventory,
                "equipped", fields("HAT", nullable(saved, "equippedHat"), "GLASSES", nullable(saved, "equippedGlasses"),
                        "DECOR", nullable(saved, "equippedDecor")),
                "activeProtection", nullable(saved, "activeProtectionId"),
                "settings", fields("music", true, "soundEffects", true, "autoSave", true,
                        "musicVolume", SettingsManager.DEFAULT_MUSIC_VOLUME, "effectsVolume", 85));
    }

    private static int count(Properties saved, String key) {
        int count = Integer.parseInt(saved.getProperty(key));
        if (count < 0 || count > saved.size()) throw new IllegalArgumentException("Invalid legacy record count.");
        return count;
    }

    private static boolean flag(Properties saved, String key) { return Boolean.parseBoolean(saved.getProperty(key)); }

    private static String nullable(Properties saved, String key) {
        String value = saved.getProperty(key);
        return value == null || value.isBlank() ? null : value;
    }
}
