package com.logismart.util;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CsvUtils {
    private CsvUtils() {}

    public static String[] splitRow(String line) {
        return line.split(",", -1);
    }

    public static Map<String, Integer> headerIndex(String[] header) {
        Map<String, Integer> columns = new LinkedHashMap<>();
        for (int i = 0; i < header.length; i++) columns.put(header[i].trim(), i);
        return columns;
    }

    public static void requireHeaders(Map<String, Integer> columns, List<String> required)
            throws IOException {
        List<String> missing = required.stream().filter(k -> !columns.containsKey(k)).toList();
        if (!missing.isEmpty()) throw new IOException("Missing required columns: " + String.join(", ", missing));
    }

    public static String value(String[] fields, Map<String, Integer> columns, String key, int row)
            throws IOException {
        Integer index = columns.get(key);
        if (index == null || index >= fields.length) {
            throw new IOException("Missing column " + key + " on row " + row);
        }
        String value = fields[index].trim();
        if (value.isEmpty()) throw new IOException("Missing value for " + key + " on row " + row);
        return value;
    }

    public static double number(String[] fields, Map<String, Integer> columns, String key, int row)
            throws IOException {
        return parseDouble(value(fields, columns, key, row), key, row);
    }

    public static int integer(String[] fields, Map<String, Integer> columns, String key, int row)
            throws IOException {
        try {
            return Integer.parseInt(value(fields, columns, key, row));
        } catch (NumberFormatException e) {
            throw new IOException("Invalid integer for " + key + " on row " + row, e);
        }
    }

    public static double parseDouble(String value, String field, int row) throws IOException {
        try {
            double parsed = Double.parseDouble(value.trim());
            if (!Double.isFinite(parsed)) throw new NumberFormatException("not finite");
            return parsed;
        } catch (NumberFormatException e) {
            throw new IOException("Invalid number for " + field + " on row " + row + ": " + value, e);
        }
    }
}
