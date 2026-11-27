package dev.esorder.util;

import net.md_5.bungee.api.ChatColor;

public final class ColorUtil {

    private ColorUtil() {}

    public static String colorize(String text) {
        if (text == null) return null;
        StringBuilder sb = new StringBuilder(text.length() * 2);
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '&' && i + 7 < text.length() && text.charAt(i + 1) == '#') {
                String hexPart = text.substring(i + 2, i + 8);
                if (hexPart.matches("[0-9A-Fa-f]{6}")) {
                    sb.append("&x");
                    for (char h : hexPart.toCharArray()) {
                        sb.append('&').append(h);
                    }
                    i += 8;
                    continue;
                }
            }
            sb.append(c);
            i++;
        }
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    public static String strip(String text) {
        if (text == null) return null;
        return ChatColor.stripColor(colorize(text));
    }
}
