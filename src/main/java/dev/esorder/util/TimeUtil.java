package dev.esorder.util;

public final class TimeUtil {

    private TimeUtil() {}

    private static final long MILLIS_PER_SECOND = 1_000L;
    private static final long MILLIS_PER_MINUTE = 60 * MILLIS_PER_SECOND;
    private static final long MILLIS_PER_HOUR   = 60 * MILLIS_PER_MINUTE;
    private static final long MILLIS_PER_DAY    = 24 * MILLIS_PER_HOUR;

    public static String formatDuration(long milliseconds) {
        if (milliseconds <= 0) return "Expired";
        long days    = milliseconds / MILLIS_PER_DAY;
        long rem     = milliseconds % MILLIS_PER_DAY;
        long hours   = rem / MILLIS_PER_HOUR;
        rem          = rem % MILLIS_PER_HOUR;
        long minutes = rem / MILLIS_PER_MINUTE;
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0 || days > 0) sb.append(hours).append("h ");
        sb.append(minutes).append("m");
        return sb.toString().trim();
    }

    public static long daysToMillis(int days) {
        return (long) days * MILLIS_PER_DAY;
    }
}
