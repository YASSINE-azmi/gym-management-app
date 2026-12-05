package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.dao.Database;
import com.gym.dao.PlanDao;
import com.gym.dao.SettingDao;
import com.gym.model.Plan;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackupServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 5, 9, 0, 0);

    @TempDir
    Path dir;
    private BackupService backups;

    @BeforeEach
    void setUp() throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("gym.db"));
        backups = new BackupService(new SettingDao(), dir.resolve("backups"));
    }

    @Test
    void dueEvery24Hours() {
        assertTrue(BackupService.due(null, NOW));
        assertFalse(BackupService.due(NOW.minusHours(23), NOW));
        assertTrue(BackupService.due(NOW.minusHours(24), NOW));
    }

    @Test
    void backupHoldsTheDataAndRunIfDueRespectsTheDay() throws Exception {
        new PlanDao().insert(new Plan(null, "Monthly", 30, 250));

        Path first = backups.runIfDue(NOW);
        assertNotNull(first);
        assertEquals(NOW, backups.lastBackup());
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + first);
             ResultSet rs = c.createStatement().executeQuery("SELECT name FROM plan")) {
            assertTrue(rs.next());
            assertEquals("Monthly", rs.getString(1));
        }

        assertNull(backups.runIfDue(NOW.plusHours(5)));             // same day: nothing
        assertNotNull(backups.runIfDue(NOW.plusHours(24)));         // next day: a new one
        assertNotNull(backups.backupNow(NOW.plusHours(24)));        // same second again: still works (-2 suffix)
        assertEquals(3, files(dir.resolve("backups")).size());
    }

    @Test
    void onlyTheNewestDailyBackupsAreKept() throws Exception {
        Path folder = dir.resolve("custom");
        backups.setDir(folder);
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("gym-before-v1-20260101-000000.db"), "upgrade copy"); // must survive
        Files.writeString(folder.resolve("notes.txt"), "not a backup");                       // must survive

        for (int day = 0; day < BackupService.KEEP + 3; day++) {
            backups.backupNow(NOW.plusDays(day));
        }

        List<String> names = files(folder);
        assertEquals(BackupService.KEEP + 2, names.size());
        assertTrue(names.contains("gym-before-v1-20260101-000000.db"));
        assertTrue(names.contains("notes.txt"));
        assertFalse(names.contains("gym-20261205-090000.db"));      // the 3 oldest daily copies are gone
        assertTrue(names.contains("gym-20261221-090000.db"));       // the newest is there
    }

    private static List<String> files(Path folder) throws Exception {
        try (Stream<Path> s = Files.list(folder)) {
            return s.map(p -> p.getFileName().toString()).toList();
        }
    }
}
