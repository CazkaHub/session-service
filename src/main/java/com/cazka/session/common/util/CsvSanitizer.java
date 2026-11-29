package com.cazka.session.common.util;

public final class CsvSanitizer {

    private CsvSanitizer() {}

    public static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (!text.isEmpty()) {
            char first = text.charAt(0);
            if (first == '='
                    || first == '+'
                    || first == '-'
                    || first == '@'
                    || first == '\t'
                    || first == '\r') {
                text = "'" + text;
            }
        }
        if (text.contains(",")
                || text.contains("\"")
                || text.contains("\n")
                || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
