package com.example.sololeveling;

import java.util.Locale;

/** Duration input and countdown arithmetic, independent of the device wall clock. */
public final class QuestTimer {
    private QuestTimer() {}
    public static final int MAX_SECONDS = 99 * 3600 + 59 * 60 + 59;

    private static int field(String text, int max) {
        if (text.isEmpty()) return 0;
        if (text.length() > 2) return -1;
        int value = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') return -1;
            value = value * 10 + (c - '0');
        }
        return value > max ? -1 : value;
    }

    /** Zero means invalid. Blank fields mean zero. */
    public static int duration(String hours, String minutes, String seconds) {
        int h = field(hours, 99), m = field(minutes, 59), s = field(seconds, 59);
        if (h < 0 || m < 0 || s < 0) return 0;
        return h * 3600 + m * 60 + s;
    }

    public static int secondsLeft(long remainingMs) {
        return (int)((Math.max(0L, remainingMs) + 999L) / 1000L);
    }

    public static String display(int seconds) {
        if (seconds >= 3600) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
        }
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
