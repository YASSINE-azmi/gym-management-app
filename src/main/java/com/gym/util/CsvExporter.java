package com.gym.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Writes CSV files that open correctly in Excel: UTF-8 with BOM (so accents show), comma-separated.
 * shortcut: comma separator suits an English-locale Excel; a French-locale Excel expects ';' — switch if the gym PC uses one.
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static void write(Path file, List<String> header, List<List<String>> rows) throws IOException {
        StringBuilder sb = new StringBuilder("﻿");
        sb.append(line(header));
        for (List<String> row : rows) {
            sb.append(line(row));
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    /** Quotes a value when it contains a comma, quote or line break; inner quotes are doubled. */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Keeps leading zeros and "+" in Excel (e.g. 0612345678 would otherwise become 612345678). */
    public static String asText(String value) {
        return value == null ? "" : "=\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static String line(List<String> values) {
        return values.stream().map(CsvExporter::escape).collect(Collectors.joining(",")) + "\r\n";
    }
}
