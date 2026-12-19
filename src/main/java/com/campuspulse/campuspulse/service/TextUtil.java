package com.campuspulse.campuspulse.service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

final class TextUtil {

    private TextUtil() {
    }

    static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String lower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    static boolean contains(String haystack, String lowerNeedle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    static List<String> tokens(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(token -> !token.isEmpty())
                .collect(Collectors.toList());
    }

    /** "cse, IT ,cse" becomes "CSE,IT"; empty or containing ALL becomes "ALL". */
    static String normalizeBranches(String raw) {
        List<String> parts = tokens(raw).stream()
                .map(token -> token.toUpperCase(Locale.ROOT))
                .distinct()
                .collect(Collectors.toList());
        if (parts.isEmpty() || parts.contains("ALL")) {
            return "ALL";
        }
        return String.join(",", parts);
    }

    /** "java,  SQL" becomes "java, SQL" (case preserved, blanks removed). */
    static String normalizeSkills(String raw) {
        List<String> parts = tokens(raw);
        return parts.isEmpty() ? null : String.join(", ", parts);
    }
}
