package dev.esorder.util;

import java.text.NumberFormat;
import java.util.Locale;

public final class NumberFormatter {

    private NumberFormatter() {}

    private static final double TRILLION = 1_000_000_000_000.0;
    private static final double BILLION  = 1_000_000_000.0;
    private static final double MILLION  = 1_000_000.0;
    private static final double THOUSAND = 1_000.0;

    public static String format(double number) {
        if (number >= TRILLION) {
            return formatWithSuffix(number / TRILLION, "T");
        } else if (number >= BILLION) {
            return formatWithSuffix(number / BILLION, "B");
        } else if (number >= MILLION) {
            return formatWithSuffix(number / MILLION, "M");
        } else if (number >= THOUSAND) {
            return formatWithSuffix(number / THOUSAND, "K");
        } else {
            long rounded = Math.round(number);
            if (number == (double) rounded) {
                return String.valueOf(rounded);
            }
            return String.format(Locale.US, "%.1f", number);
        }
    }

    private static String formatWithSuffix(double value, String suffix) {
        long rounded = Math.round(value);
        if (value == (double) rounded || Math.abs(value - rounded) < 0.05) {
            return rounded + suffix;
        }
        return String.format(Locale.US, "%.1f", value) + suffix;
    }

    public static double parse(String input) {
        if (input == null || input.isBlank()) {
            throw new NumberFormatException("Input is null or blank.");
        }
        String trimmed = input.trim();
        char last = Character.toLowerCase(trimmed.charAt(trimmed.length() - 1));
        double multiplier = switch (last) {
            case 'k' -> THOUSAND;
            case 'm' -> MILLION;
            case 'b' -> BILLION;
            case 't' -> TRILLION;
            default  -> 1.0;
        };
        String numberPart = (multiplier != 1.0)
                ? trimmed.substring(0, trimmed.length() - 1)
                : trimmed;
        try {
            return Double.parseDouble(numberPart) * multiplier;
        } catch (NumberFormatException e) {
            throw new NumberFormatException("Cannot parse number: \"" + input + "\"");
        }
    }

    public static String formatPrice(double price) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(price);
    }
}
