package com.gym.util;

import com.gym.dao.Database;
import com.gym.dao.SettingDao;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Daily copies of the database: made at startup when the last one is 24 hours old or more, or on demand.
 * Only the newest {@link #KEEP} daily copies are kept; the "gym-before-vN" copies made before a database
 * upgrade are never deleted. Restoring stays a manual file copy (README), so data is never overwritten by mistake.
 */
public class BackupService {

    public static final int KEEP = 14;

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final Pattern DAILY = Pattern.compile("gym-\\d{8}-\\d{6}(-\\d+)?\\.db");
    private static final String DIR_KEY = "backup_dir";
    private static final String LAST_KEY = "last_backup_at";

    private final SettingDao settings;
    private final Path defaultDir;

    public BackupService(SettingDao settings, Path defaultDir) {
        this.settings = settings;
        this.defaultDir = defaultDir;
    }

    public Path dir() throws SQLException {
        return Path.of(settings.get(DIR_KEY, defaultDir.toString()));
    }

    public void setDir(Path dir) throws SQLException {
        settings.set(DIR_KEY, dir.toAbsolutePath().toString());
    }

    /** When the last automatic or manual backup was made, or null if never. */
    public LocalDateTime lastBackup() throws SQLException {
        String last = settings.get(LAST_KEY, null);
        return last == null ? null : LocalDateTime.parse(last);
    }

    public static boolean due(LocalDateTime last, LocalDateTime now) {
        return last == null || !last.plusHours(24).isAfter(now);
    }

    /** Makes a backup if the last one is 24 hours old or more. Returns the new file, or null if none was due. */
    public Path runIfDue(LocalDateTime now) throws SQLException, IOException {
        return due(lastBackup(), now) ? backupNow(now) : null;
    }

    /** Copies the database to the backup folder now, then deletes daily copies beyond the newest {@link #KEEP}. */
    public Path backupNow(LocalDateTime now) throws SQLException, IOException {
        Path dir = dir();
        Path target = dir.resolve("gym-" + now.format(STAMP) + ".db");
        for (int i = 2; Files.exists(target); i++) { // two backups in the same second
            target = dir.resolve("gym-" + now.format(STAMP) + "-" + i + ".db");
        }
        Database.backupTo(target);
        settings.set(LAST_KEY, now.withNano(0).toString());
        rotate(dir, KEEP);
        return target;
    }

    /** Deletes the oldest daily backups so only {@code keep} remain. Other files in the folder are left alone. */
    static void rotate(Path dir, int keep) throws IOException {
        List<Path> daily;
        try (Stream<Path> files = Files.list(dir)) {
            daily = files.filter(p -> DAILY.matcher(p.getFileName().toString()).matches())
                    .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed()) // newest first
                    .toList();
        }
        for (Path old : daily.subList(Math.min(keep, daily.size()), daily.size())) {
            Files.delete(old);
        }
    }
}
