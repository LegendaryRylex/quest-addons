package dev.rylex.questaddons.client;

import org.jetbrains.annotations.Nullable;

public record CustomSnippet(
        String name, String text, @Nullable SnippetBind bind) {}
