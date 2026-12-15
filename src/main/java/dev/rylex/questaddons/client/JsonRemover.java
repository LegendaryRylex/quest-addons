package dev.rylex.questaddons.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public final class JsonRemover {
    private static final Map<String, Character> COLORS = Map.ofEntries(
            Map.entry("black", '0'),
            Map.entry("dark_blue", '1'),
            Map.entry("dark_green", '2'),
            Map.entry("dark_aqua", '3'),
            Map.entry("dark_red", '4'),
            Map.entry("dark_purple", '5'),
            Map.entry("gold", '6'),
            Map.entry("gray", '7'),
            Map.entry("dark_gray", '8'),
            Map.entry("blue", '9'),
            Map.entry("green", 'a'),
            Map.entry("aqua", 'b'),
            Map.entry("red", 'c'),
            Map.entry("light_purple", 'd'),
            Map.entry("yellow", 'e'),
            Map.entry("white", 'f'));
    private static final List<Map.Entry<String, Character>> FLAGS = List.of(
            Map.entry("bold", 'l'),
            Map.entry("italic", 'o'),
            Map.entry("underlined", 'n'),
            Map.entry("strikethrough", 'm'),
            Map.entry("obfuscated", 'k'));
    private static final String IMAGE_TAG = "{image:";
    private static final Format PLAIN = new Format(null, "");

    private JsonRemover() {}

    /** Line numbers in {@code unreadable} are 1-based. */
    public record Result(String text, int removed, List<Integer> unreadable) {}

    public record Names(Function<String, Optional<String>> translations, Function<String, String> keys) {}

    private record Format(String color, String flags) {}

    private record Run(String text, Format format, boolean raw) {}

    public static Result remove(String text, int from, int to, Names names) {
        String[] lines = text.split("\n", -1);
        int first = lineOf(text, from);
        int last = lineOf(text, Math.max(from, to));
        int removed = 0;
        List<Integer> unreadable = new ArrayList<>();
        for (int i = first; i <= last; i++) {
            String raw = lines[i];
            String line = raw.trim();
            if (!ComponentJsonRepair.looksLikeComponent(line)) {
                continue;
            }
            Optional<String> plain = toLegacy(line, names);
            if (plain.isEmpty()) {
                unreadable.add(i + 1);
                continue;
            }
            String indent = raw.substring(0, raw.length() - raw.stripLeading().length());
            lines[i] = indent + plain.get() + raw.substring(raw.stripTrailing().length());
            removed++;
        }
        return new Result(String.join("\n", lines), removed, List.copyOf(unreadable));
    }

    public static Optional<String> toLegacy(String line, Names names) {
        try {
            return LenientJson.parse(line).map(ComponentJsonRepair::repairLine).map(json -> toLegacy(json, names));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public static String toLegacy(JsonElement json, Names names) {
        List<Run> runs = new ArrayList<>();
        walk(json, PLAIN, names, runs);
        StringBuilder out = new StringBuilder();
        Format current = PLAIN;
        for (Run run : runs) {
            if (run.text().isEmpty()) {
                continue;
            }
            out.append(codes(current, run.format()));
            current = run.format();
            out.append(run.raw() ? run.text() : escape(run.text()));
        }
        return out.toString();
    }

    private static void walk(JsonElement json, Format parent, Names names, List<Run> runs) {
        if (json == null || json.isJsonNull()) {
            return;
        }
        if (json.isJsonPrimitive()) {
            runs.add(new Run(json.getAsString(), parent, false));
            return;
        }
        if (json.isJsonArray()) {
            JsonArray array = json.getAsJsonArray();
            if (array.isEmpty()) {
                return;
            }
            JsonElement head = array.get(0);
            walk(head, parent, names, runs);
            Format base = head.isJsonObject() ? format(head.getAsJsonObject(), parent) : parent;
            for (int i = 1; i < array.size(); i++) {
                walk(array.get(i), base, names, runs);
            }
            return;
        }
        JsonObject object = json.getAsJsonObject();
        Format format = format(object, parent);
        content(object, format, names).ifPresent(runs::add);
        if (object.has("extra") && object.get("extra").isJsonArray()) {
            object.getAsJsonArray("extra").forEach(child -> walk(child, format, names, runs));
        }
    }

    private static Optional<Run> content(JsonObject object, Format format, Names names) {
        if (object.has("text")) {
            return Optional.of(new Run(string(object.get("text")), format, false));
        }
        if (object.has("translate")) {
            String key = string(object.get("translate"));
            Optional<String> translated = names.translations().apply(key);
            String fallback = object.has("fallback") ? string(object.get("fallback")) : null;
            boolean substitutable = !object.has("with") && key.indexOf(':') < 0 && key.indexOf('}') < 0;
            if (substitutable && (translated.isPresent() || fallback == null)) {
                return Optional.of(new Run("{" + key + "}", format, true));
            }
            return Optional.of(new Run(translated.orElse(fallback == null ? key : fallback), format, false));
        }
        if (object.has("keybind")) {
            return Optional.of(new Run(names.keys().apply(string(object.get("keybind"))), format, false));
        }
        return Optional.empty();
    }

    private static Format format(JsonObject object, Format parent) {
        String color = parent.color();
        if (object.has("color")) {
            color = colorCode(string(object.get("color"))).orElse(color);
        }
        StringBuilder flags = new StringBuilder();
        for (Map.Entry<String, Character> flag : FLAGS) {
            boolean on = parent.flags().indexOf(flag.getValue()) >= 0;
            JsonElement value = object.get(flag.getKey());
            if (value != null && value.isJsonPrimitive()) {
                on = value.getAsJsonPrimitive().isBoolean()
                        ? value.getAsBoolean()
                        : Boolean.parseBoolean(value.getAsString());
            }
            if (on) {
                flags.append(flag.getValue());
            }
        }
        return new Format(color, flags.toString());
    }

    private static Optional<String> colorCode(String color) {
        String name = color.trim().toLowerCase(Locale.ROOT);
        if (COLORS.containsKey(name)) {
            return Optional.of(String.valueOf(COLORS.get(name)));
        }
        if (name.matches("#[0-9a-f]{6}")) {
            return Optional.of(name.toUpperCase(Locale.ROOT));
        }
        return Optional.empty();
    }

    private static String codes(Format from, Format to) {
        if (from.equals(to)) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        Format current = from;
        boolean dropsFlag = from.flags().chars().anyMatch(flag -> to.flags().indexOf(flag) < 0);
        if (dropsFlag || (from.color() != null && to.color() == null)) {
            out.append("&r");
            current = PLAIN;
        }
        if (to.color() != null && !Objects.equals(current.color(), to.color())) {
            out.append('&').append(to.color());
        }
        for (char flag : to.flags().toCharArray()) {
            if (current.flags().indexOf(flag) < 0) {
                out.append('&').append(flag);
            }
        }
        return out.toString();
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '{' && text.startsWith(IMAGE_TAG, i) && text.indexOf('}', i) > 0) {
                int end = text.indexOf('}', i) + 1;
                out.append(text, i, end);
                i = end;
                continue;
            }
            switch (c) {
                case '&', '§', '\\', '{' -> out.append('\\').append(c);
                case '\n' -> out.append("\\n");
                default -> out.append(c);
            }
            i++;
        }
        return out.toString();
    }

    private static String string(JsonElement json) {
        return json.isJsonPrimitive() ? json.getAsString() : "";
    }

    private static int lineOf(String text, int pos) {
        int line = 0;
        int end = Math.min(pos, text.length());
        for (int i = 0; i < end; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }
}
