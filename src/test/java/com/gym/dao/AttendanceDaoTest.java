package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gym.model.Attendance;
import com.gym.model.Member;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AttendanceDaoTest {

    @Test
    void visitsByMemberAndByDay(@TempDir Path dir) throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("test.db"));
        MemberDao members = new MemberDao();
        int sara = members.insert(new Member(null, "Sara", "Alami", "0611111111", null, null, null, LocalDate.of(2026, 1, 1), null));
        int omar = members.insert(new Member(null, "Omar", "Bennani", "0622222222", null, null, null, LocalDate.of(2026, 1, 1), null));

        AttendanceDao dao = new AttendanceDao();
        dao.checkIn(sara, LocalDateTime.of(2026, 12, 4, 23, 59, 59));
        dao.checkIn(sara, LocalDateTime.of(2026, 12, 5, 0, 0, 0));
        dao.checkIn(omar, LocalDateTime.of(2026, 12, 5, 18, 30, 15, 999));
        dao.checkIn(omar, LocalDateTime.of(2026, 12, 6, 0, 0, 0));

        assertEquals(List.of(
                new Attendance(omar, "Omar Bennani", LocalDateTime.of(2026, 12, 5, 18, 30, 15)),
                new Attendance(sara, "Sara Alami", LocalDateTime.of(2026, 12, 5, 0, 0, 0))),
                dao.findOn(LocalDate.of(2026, 12, 5))); // midnight edges: only Dec 5, newest first

        assertEquals(2, dao.findByMember(sara).size());

        // latest check-in on a given day, used to warn before a second check-in
        assertEquals(java.util.Optional.of(LocalDateTime.of(2026, 12, 5, 0, 0)), dao.lastOn(sara, LocalDate.of(2026, 12, 5)));
        assertEquals(java.util.Optional.empty(), dao.lastOn(sara, LocalDate.of(2026, 12, 6)));
        assertEquals(java.util.Optional.of(LocalDateTime.of(2026, 12, 6, 0, 0)), dao.lastOn(omar, LocalDate.of(2026, 12, 6)));
        assertEquals(LocalDateTime.of(2026, 12, 6, 0, 0), dao.findByMember(omar).get(0).checkedInAt());
    }
}
