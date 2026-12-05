package schedule.assist.demo.util;

/**
 * Utility methods for parsing, validating, formatting, and comparing task times (HH:mm).
 */
public final class TimeUtils {

    private TimeUtils() {}

    /**
     * Parses a time string like "9:50" or "09:50" into minutes since midnight [0..1439].
     * Returns -1 if the format or numeric bounds are invalid.
     */
    public static int parseToMinutes(String time) {
        if (time == null || time.isBlank()) {
            return -1;
        }
        String trimmed = time.trim();
        String[] parts = trimmed.split(":");
        if (parts.length != 2) {
            return -1;
        }
        try {
            int hour = Integer.parseInt(parts[0].trim());
            int minute = Integer.parseInt(parts[1].trim());
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                return -1;
            }
            return hour * 60 + minute;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static boolean isValidTime(String time) {
        return parseToMinutes(time) >= 0;
    }

    /**
     * Returns a sortable minute value; invalid times sort to the end (Integer.MAX_VALUE).
     */
    public static int sortKey(String time) {
        int mins = parseToMinutes(time);
        return mins >= 0 ? mins : Integer.MAX_VALUE;
    }

    /**
     * Formats a valid time into canonical two-digit HH:mm (e.g. "9:50" -> "09:50").
     * If invalid, returns the trimmed input unchanged.
     */
    public static String normalizeDisplay(String time) {
        if (time == null) return "";
        int mins = parseToMinutes(time);
        if (mins < 0) return time.trim();
        return String.format("%02d:%02d", mins / 60, mins % 60);
    }

    /**
     * Compares two time strings by actual clock minute so "9:50" and "09:50" are treated as equal.
     */
    public static boolean isSameTimeSlot(String timeA, String timeB) {
        if (timeA == null || timeB == null) {
            return false;
        }
        int minA = parseToMinutes(timeA);
        int minB = parseToMinutes(timeB);
        if (minA >= 0 && minB >= 0) {
            return minA == minB;
        }
        String a = timeA.trim();
        String b = timeB.trim();
        return !a.isEmpty() && a.equals(b);
    }

    /**
     * Maps time to a legacy Y coordinate for backward-compatible JSON persistence.
     */
    public static double legacyLayoutY(String time) {
        int mins = parseToMinutes(time);
        if (mins < 0) return 90.0;
        double ratio = (mins - 7 * 60.0) / ((21 - 7) * 60.0);
        return 90.0 + (560.0 * ratio);
    }
}
