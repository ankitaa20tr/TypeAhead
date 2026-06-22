package com.typeahead.util;

/**
 * Small helper for normalizing user input before cache keys / DB lookups.
 */
public final class StringUtils {

    private StringUtils() {
    }

    public static String normalizePrefix(String input) {
        if (input == null) {
            return "";
        }
        return input.trim();
    }

    public static boolean isBlank(String input) {
        return input == null || input.trim().isEmpty();
    }
}
