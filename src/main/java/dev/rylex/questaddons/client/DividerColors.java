package dev.rylex.questaddons.client;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public final class DividerColors {
    public static final int NONE = -1;
    public static final int RAINBOW = -2;
    public static final String RAINBOW_NAME = "rainbow";

    private static final Map<String, Integer> NAMED = new LinkedHashMap<>();

    static {
        NAMED.put("white", 0xFFFFFF);
        NAMED.put("gray", 0xAAAAAA);
        NAMED.put("dark_gray", 0x555555);
        NAMED.put("black", 0x000000);
        NAMED.put("red", 0xFF5555);
        NAMED.put("dark_red", 0xAA0000);
        NAMED.put("gold", 0xFFAA00);
        NAMED.put("yellow", 0xFFFF55);
        NAMED.put("green", 0x55FF55);
        NAMED.put("dark_green", 0x00AA00);
        NAMED.put("aqua", 0x55FFFF);
        NAMED.put("dark_aqua", 0x00AAAA);
        NAMED.put("blue", 0x5555FF);
        NAMED.put("dark_blue", 0x0000AA);
        NAMED.put("light_purple", 0xFF55FF);
        NAMED.put("dark_purple", 0xAA00AA);
    }

    private DividerColors() {}

    public static Map<String, Integer> named() {
        return Collections.unmodifiableMap(NAMED);
    }

    public static OptionalInt parse(String raw) {
        String value = raw.toLowerCase(Locale.ROOT);
        if (value.equals(RAINBOW_NAME)) {
            return OptionalInt.of(RAINBOW);
        }
        Integer named = NAMED.get(value);
        if (named != null) {
            return OptionalInt.of(named);
        }
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (!hex.matches("[0-9a-f]{6}")) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(Integer.parseInt(hex, 16));
    }

    public static Optional<String> name(int rgb) {
        if (rgb == RAINBOW) {
            return Optional.of(RAINBOW_NAME);
        }
        return NAMED.entrySet().stream()
                .filter(entry -> entry.getValue() == rgb)
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public static String text(int rgb) {
        return name(rgb).orElseGet(() -> String.format(Locale.ROOT, "#%06X", rgb));
    }
}
