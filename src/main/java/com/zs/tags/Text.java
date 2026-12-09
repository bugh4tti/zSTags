package com.zs.tags;

import org.bukkit.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {

    // Acepta #RRGGBB y &#RRGGBB (el formato por letra es #RRGGBB&lX)
    private static final Pattern HEX = Pattern.compile("&?#([A-Fa-f0-9]{6})");

    private Text() {
    }

    public static String color(String s) {
        if (s == null) return "";
        Matcher m = HEX.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            StringBuilder rep = new StringBuilder();
            rep.append(ChatColor.COLOR_CHAR).append('x');
            for (char c : m.group(1).toCharArray()) {
                rep.append(ChatColor.COLOR_CHAR).append(c);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(rep.toString()));
        }
        m.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    public static String strip(String s) {
        return ChatColor.stripColor(color(s));
    }
}
