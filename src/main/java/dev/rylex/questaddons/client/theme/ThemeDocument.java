package dev.rylex.questaddons.client.theme;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

public final class ThemeDocument {
    public static final String ALL = "*";

    private final LinkedHashMap<String, LinkedHashMap<String, String>> sections = new LinkedHashMap<>();

    public static ThemeDocument parse(String text) {
        return parse(Arrays.asList(text.split("\\R", -1)));
    }

    public static ThemeDocument parse(List<String> lines) {
        ThemeDocument document = new ThemeDocument();
        String current = null;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("//")) {
                continue;
            }
            if (isHeader(line)) {
                current = headerSelector(line);
                if (current.isEmpty()) {
                    current = null;
                }
                continue;
            }
            if (current == null) {
                continue;
            }
            String[] parts = line.split(":", 2);
            if (parts.length == 2) {
                String key = parts[0].trim();
                String value = parts[1].trim();
                if (!key.isEmpty() && !value.isEmpty()) {
                    document.set(current, key, value);
                }
            }
        }
        return document;
    }

    public static String normalizeSelector(String selector) {
        return selector.replaceAll("\\s", "");
    }

    public static boolean isHeader(String trimmed) {
        return trimmed.length() > 2 && trimmed.startsWith("[") && trimmed.indexOf(']') >= 2;
    }

    public static String headerSelector(String trimmed) {
        return normalizeSelector(trimmed.substring(1, trimmed.indexOf(']')));
    }

    @Nullable
    public String get(String selector, String key) {
        Map<String, String> section = sections.get(normalizeSelector(selector));
        return section == null ? null : section.get(key);
    }

    public boolean has(String selector, String key) {
        return get(selector, key) != null;
    }

    public void set(String selector, String key, @Nullable String value) {
        String normalized = normalizeSelector(selector);
        if (value == null || value.isBlank()) {
            remove(normalized, key);
            return;
        }
        sections.computeIfAbsent(normalized, ignored -> new LinkedHashMap<>()).put(key, value.trim());
    }

    public void remove(String selector, String key) {
        String normalized = normalizeSelector(selector);
        Map<String, String> section = sections.get(normalized);
        if (section == null) {
            return;
        }
        section.remove(key);
        if (section.isEmpty()) {
            sections.remove(normalized);
        }
    }

    public void clearSelector(String selector) {
        sections.remove(normalizeSelector(selector));
    }

    public Map<String, String> section(String selector) {
        Map<String, String> section = sections.get(normalizeSelector(selector));
        return section == null ? Map.of() : Collections.unmodifiableMap(section);
    }

    public Set<String> selectors() {
        return Collections.unmodifiableSet(sections.keySet());
    }

    public boolean isEmpty() {
        return sections.isEmpty();
    }

    public int size() {
        return sections.values().stream().mapToInt(Map::size).sum();
    }

    public int size(String selector) {
        return section(selector).size();
    }

    public void putAll(ThemeDocument other) {
        other.sections.forEach((selector, props) -> props.forEach((key, value) -> set(selector, key, value)));
    }

    public ThemeDocument copy() {
        ThemeDocument copy = new ThemeDocument();
        copy.putAll(this);
        return copy;
    }

    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        List<String> order = new ArrayList<>(sections.keySet());
        if (order.remove(ALL)) {
            order.addFirst(ALL);
        }
        for (String selector : order) {
            Map<String, String> props = sections.get(selector);
            if (!lines.isEmpty()) {
                lines.add("");
            }
            lines.add("[" + selector + "]");
            props.forEach((key, value) -> lines.add(key + ": " + value));
        }
        return lines;
    }

    public String text() {
        List<String> lines = lines();
        return lines.isEmpty() ? "" : String.join("\n", lines) + "\n";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ThemeDocument document && sections.equals(document.sections);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sections);
    }

    @Override
    public String toString() {
        return text();
    }
}
