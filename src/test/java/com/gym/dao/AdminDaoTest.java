package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AdminDaoTest {

    @Test
    void createCheckAndChangePassword(@TempDir Path dir) throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("test.db"));
        AdminDao dao = new AdminDao();

        assertFalse(dao.exists());
        assertFalse(dao.checkPassword("anything"));

        dao.setPassword("first-pass");
        assertTrue(dao.exists());
        assertTrue(dao.checkPassword("first-pass"));
        assertFalse(dao.checkPassword("wrong"));

        dao.setPassword("second-pass");
        assertTrue(dao.checkPassword("second-pass"));
        assertFalse(dao.checkPassword("first-pass"));
    }
}
