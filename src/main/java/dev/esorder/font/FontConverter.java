package dev.esorder.font;

public final class FontConverter {

    private FontConverter() {}

    private static char toSmallCaps(char c) {
        return switch (c) {
            case 'a', 'A' -> 'ᴀ';
            case 'b', 'B' -> 'ʙ';
            case 'c', 'C' -> 'ᴄ';
            case 'd', 'D' -> 'ᴅ';
            case 'e', 'E' -> 'ᴇ';
            case 'f', 'F' -> 'ꜰ';
            case 'g', 'G' -> 'ɢ';
            case 'h', 'H' -> 'ʜ';
            case 'i', 'I' -> 'ɪ';
            case 'j', 'J' -> 'ᴊ';
            case 'k', 'K' -> 'ᴋ';
            case 'l', 'L' -> 'ʟ';
            case 'm', 'M' -> 'ᴍ';
            case 'n', 'N' -> 'ɴ';
            case 'o', 'O' -> 'ᴏ';
            case 'p', 'P' -> 'ᴘ';
            case 'q', 'Q' -> 'ǫ';
            case 'r', 'R' -> 'ʀ';
            case 's', 'S' -> 'ѕ';
            case 't', 'T' -> 'ᴛ';
            case 'u', 'U' -> 'ᴜ';
            case 'v', 'V' -> 'ᴠ';
            case 'w', 'W' -> 'ᴡ';
            case 'x', 'X' -> 'x';
            case 'y', 'Y' -> 'ʏ';
            case 'z', 'Z' -> 'ᴢ';
            default -> c;
        };
    }

    private static char turkishToSmallCaps(char c) {
        return switch (c) {
            case 'ü', 'Ü' -> 'ᴜ';
            case 'ş', 'Ş' -> 'ѕ';
            case 'ö', 'Ö' -> 'ᴏ';
            case 'ç', 'Ç' -> 'ᴄ';
            case 'ğ', 'Ğ' -> 'ɢ';
            case 'İ', 'ı' -> 'ɪ';
            default -> '\0';
        };
    }

    public static String convert(String text) {
        if (text == null) return null;
        StringBuilder sb = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '&' && i + 1 < text.length()) {
                char next = text.charAt(i + 1);
                if (next == '#' && i + 7 < text.length()) {
                    String hexPart = text.substring(i + 2, i + 8);
                    if (hexPart.matches("[0-9A-Fa-f]{6}")) {
                        sb.append(text, i, i + 8);
                        i += 8;
                        continue;
                    }
                }
                if (isColorCode(next)) {
                    sb.append(c);
                    sb.append(next);
                    i += 2;
                    continue;
                }
            }
            char turkish = turkishToSmallCaps(c);
            if (turkish != '\0') {
                sb.append(turkish);
            } else {
                sb.append(toSmallCaps(c));
            }
            i++;
        }
        return sb.toString();
    }

    private static boolean isColorCode(char c) {
        return (c >= '0' && c <= '9')
                || (c >= 'a' && c <= 'f')
                || (c >= 'A' && c <= 'F')
                || c == 'k' || c == 'K'
                || c == 'l' || c == 'L'
                || c == 'm' || c == 'M'
                || c == 'n' || c == 'N'
                || c == 'o' || c == 'O'
                || c == 'r' || c == 'R'
                || c == 'x' || c == 'X'
                || c == '#';
    }
}
