package dev.rylex.questaddons.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

public final class PerLineWrap {
    private PerLineWrap() {}

    public static Optional<ElementInsertion.Result> apply(
            String text,
            int start,
            int end,
            UnaryOperator<String> template,
            BiFunction<String, String, String> plainToJson) {
        List<int[]> segments = new ArrayList<>();
        int from = start;
        while (from <= end) {
            int newline = text.indexOf('\n', from);
            int to = newline < 0 || newline > end ? end : newline;
            if (to > from && !text.substring(from, to).isBlank()) {
                segments.add(new int[] {from, to});
            }
            from = to + 1;
        }
        if (segments.isEmpty()) {
            return Optional.empty();
        }
        String current = text;
        int cursor = 0;
        for (int i = segments.size() - 1; i >= 0; i--) {
            int[] segment = segments.get(i);
            Optional<String> element = ToolbarElements.fromTemplate(template, text.substring(segment[0], segment[1]));
            if (element.isEmpty()) {
                return Optional.empty();
            }
            ElementInsertion.Result result = ElementInsertion.insert(
                    current, segment[0], segment[1], element.get(), marked -> plainToJson.apply(marked, element.get()));
            if (i == segments.size() - 1) {
                cursor = result.cursor();
            } else {
                cursor += result.text().length() - current.length();
            }
            current = result.text();
        }
        return Optional.of(new ElementInsertion.Result(current, cursor));
    }
}
