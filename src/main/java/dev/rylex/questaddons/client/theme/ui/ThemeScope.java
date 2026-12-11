package dev.rylex.questaddons.client.theme.ui;

import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeDocument;
import dev.rylex.questaddons.client.theme.ThemeSession;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public record ThemeScope(String selector, Component label, boolean everywhere) {
    public static final ThemeScope EVERYWHERE =
            new ThemeScope(ThemeDocument.ALL, Component.translatable("questaddons.theme.scope.everywhere"), true);
    public static final ThemeScope BASE =
            new ThemeScope(ThemeDocument.ALL, Component.translatable("questaddons.theme.scope.base"), false);

    public List<String> targets(String key) {
        if (!everywhere) {
            return List.of(selector);
        }
        Set<String> targets = new LinkedHashSet<>();
        targets.add(ThemeDocument.ALL);
        targets.addAll(LiveTheme.packSelectorsDefining(key));
        ThemeDocument draft = ThemeSession.draft();
        for (String section : draft.selectors()) {
            if (draft.has(section, key)) {
                targets.add(section);
            }
        }
        return List.copyOf(targets);
    }

    @Nullable
    public String draftValue(String key) {
        return ThemeSession.draft().get(selector, key);
    }

    public boolean hasDraft(String key) {
        if (!everywhere) {
            return ThemeSession.draft().has(selector, key);
        }
        for (String section : ThemeSession.draft().selectors()) {
            if (ThemeSession.draft().has(section, key)) {
                return true;
            }
        }
        return false;
    }

    public boolean unsaved(String key) {
        for (String target : everywhere ? targets(key) : List.of(selector)) {
            String draft = ThemeSession.draft().get(target, key);
            String saved = ThemeSession.saved().get(target, key);
            if (draft == null ? saved != null : !draft.equals(saved)) {
                return true;
            }
        }
        return false;
    }

    public void write(String key, @Nullable String value) {
        ThemeSession.editMany(targets(key), key, value);
    }

    public void reset(String key) {
        ThemeSession.editMany(targets(key), key, null);
    }

    public boolean sameAs(ThemeScope other) {
        return everywhere == other.everywhere && selector.equals(other.selector);
    }
}
