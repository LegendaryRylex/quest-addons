package dev.rylex.questaddons.client.theme;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ThemeFileMerge {
    private ThemeFileMerge() {}

    private record Section(int header, int end, Map<String, Integer> keys) {}

    public static String merge(String original, ThemeDocument changes) {
        String newline = original.contains("\r\n") ? "\r\n" : "\n";
        boolean trailing = original.isEmpty() || original.endsWith("\n");
        List<String> lines = new ArrayList<>(Arrays.asList(original.split("\\R", -1)));
        if (!lines.isEmpty() && lines.getLast().isEmpty()) {
            lines.removeLast();
        }
        for (String selector : changes.selectors()) {
            Map<String, String> props = changes.section(selector);
            Section section = find(lines, selector);
            if (section == null) {
                while (!lines.isEmpty() && lines.getLast().isBlank()) {
                    lines.removeLast();
                }
                if (!lines.isEmpty()) {
                    lines.add("");
                }
                lines.add("[" + selector + "]");
                props.forEach((key, value) -> lines.add(key + ": " + value));
                continue;
            }
            int insertAt = section.end() + 1;
            for (Map.Entry<String, String> entry : props.entrySet()) {
                Integer at = section.keys().get(entry.getKey());
                if (at != null) {
                    lines.set(at, replaceValue(lines.get(at), entry.getValue()));
                } else {
                    lines.add(insertAt, entry.getKey() + ": " + entry.getValue());
                    insertAt++;
                }
            }
        }
        String joined = String.join(newline, lines);
        return trailing && !joined.isEmpty() ? joined + newline : joined;
    }

    private static Section find(List<String> lines, String selector) {
        String wanted = ThemeDocument.normalizeSelector(selector);
        Section found = null;
        for (int i = 0; i < lines.size(); i++) {
            String trimmed = lines.get(i).trim();
            if (!ThemeDocument.isHeader(trimmed)
                    || !ThemeDocument.headerSelector(trimmed).equals(wanted)) {
                continue;
            }
            Map<String, Integer> keys = new LinkedHashMap<>();
            int end = i;
            for (int j = i + 1; j < lines.size(); j++) {
                String line = lines.get(j).trim();
                if (ThemeDocument.isHeader(line)) {
                    break;
                }
                String[] parts = line.split(":", 2);
                if (!line.startsWith("//")
                        && parts.length == 2
                        && !parts[0].trim().isEmpty()) {
                    keys.put(parts[0].trim(), j);
                    end = j;
                }
            }
            found = new Section(i, end, keys);
        }
        return found;
    }

    private static String replaceValue(String line, String value) {
        int colon = line.indexOf(':');
        int start = colon + 1;
        while (start < line.length() && Character.isWhitespace(line.charAt(start))) {
            start++;
        }
        String prefix = line.substring(0, start);
        return (start == colon + 1 ? prefix + " " : prefix) + value;
    }
}
