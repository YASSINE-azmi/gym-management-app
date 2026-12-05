package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvExporterTest {

    @Test
    void escapesOnlyWhenNeeded() {
        assertEquals("Alami", CsvExporter.escape("Alami"));
        assertEquals("", CsvExporter.escape(null));
        assertEquals("\"Alami, Sara\"", CsvExporter.escape("Alami, Sara"));
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escape("say \"hi\""));
        assertEquals("\"line1\nline2\"", CsvExporter.escape("line1\nline2"));
    }

    @Test
    void writesBomHeaderAndRowsWithPhoneKeptAsText(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("out.csv");
        CsvExporter.write(file, List.of("Name", "Phone", "Note"),
                List.of(Arrays.asList("Hélène", CsvExporter.asText("0612345678"), null)));

        String content = Files.readString(file, StandardCharsets.UTF_8);
        assertEquals("﻿Name,Phone,Note\r\nHélène,\"=\"\"0612345678\"\"\",\r\n", content);
    }
}
