package dev.rylex.questaddons.client;

public final class LineInsertion {
    private LineInsertion() {}

    public static int[] bounds(String text, int cursor) {
        int at = Math.max(0, Math.min(cursor, text.length()));
        int lineStart = text.lastIndexOf('\n', at - 1) + 1;
        int newline = text.indexOf('\n', at);
        return new int[] {lineStart, newline < 0 ? text.length() : newline};
    }

    public static ElementInsertion.Result replace(String text, int start, int end, String line) {
        return new ElementInsertion.Result(
                text.substring(0, start) + line + text.substring(end), start + line.length());
    }

    public static ElementInsertion.Result insert(String text, int cursor, String line) {
        int at = Math.max(0, Math.min(cursor, text.length()));
        int lineStart = text.lastIndexOf('\n', at - 1) + 1;
        int newline = text.indexOf('\n', at);
        int lineEnd = newline < 0 ? text.length() : newline;
        if (text.substring(lineStart, lineEnd).isBlank()) {
            return new ElementInsertion.Result(
                    text.substring(0, lineStart) + line + text.substring(lineEnd), lineStart + line.length());
        }
        return new ElementInsertion.Result(
                text.substring(0, lineEnd) + "\n" + line + text.substring(lineEnd), lineEnd + 1 + line.length());
    }
}
