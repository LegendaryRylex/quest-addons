package dev.rylex.questaddons.client;

import java.util.regex.Pattern;

public record SnippetBind(String key, boolean ctrl, boolean shift, boolean alt) {
    private static final Pattern FUNCTION_KEY = Pattern.compile("key\\.keyboard\\.f([1-9]|1[0-9]|2[0-4])");

    public boolean allowed() {
        return ctrl || alt || FUNCTION_KEY.matcher(key).matches();
    }

    public boolean matches(SnippetBind pressed) {
        return allowed() && equals(pressed);
    }
}
