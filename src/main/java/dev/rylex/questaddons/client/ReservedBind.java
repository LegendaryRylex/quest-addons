package dev.rylex.questaddons.client;

public record ReservedBind(SnippetBind bind, boolean exact) {
    public static ReservedBind exactly(String key, boolean ctrl, boolean shift, boolean alt) {
        return new ReservedBind(new SnippetBind(key, ctrl, shift, alt), true);
    }

    public static ReservedBind atLeast(String key, boolean ctrl, boolean shift, boolean alt) {
        return new ReservedBind(new SnippetBind(key, ctrl, shift, alt), false);
    }

    public boolean covers(SnippetBind other) {
        if (exact) {
            return bind.equals(other);
        }
        return bind.key().equals(other.key())
                && (!bind.ctrl() || other.ctrl())
                && (!bind.shift() || other.shift())
                && (!bind.alt() || other.alt());
    }
}
