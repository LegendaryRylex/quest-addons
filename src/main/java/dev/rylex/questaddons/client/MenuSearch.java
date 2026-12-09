package dev.rylex.questaddons.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.jetbrains.annotations.Nullable;

public final class MenuSearch {
    private static final String MOD_PREFIX = "@";
    private static final String VANILLA = "minecraft";

    private MenuSearch() {}

    public static boolean hasModTerm(@Nullable String query) {
        return query != null && Arrays.stream(terms(query)).anyMatch(term -> term.startsWith(MOD_PREFIX));
    }

    public static boolean matches(String title, List<String> modKeys, String query) {
        List<String> words = new ArrayList<>();
        for (String term : terms(query)) {
            if (term.startsWith(MOD_PREFIX)) {
                String mod = squash(term.substring(MOD_PREFIX.length()));
                if (modKeys.stream().noneMatch(key -> key.contains(mod))) {
                    return false;
                }
            } else {
                words.add(term);
            }
        }
        return title.toLowerCase(Locale.ROOT).contains(String.join(" ", words));
    }

    public static String squash(String text) {
        return text.toLowerCase(Locale.ROOT).replace(" ", "");
    }

    public static List<String> keybindOwners(String name, String category, Predicate<String> isMod) {
        List<String> owners = Stream.of(name, category)
                .flatMap(key -> Arrays.stream(key.split("[.:]")))
                .map(segment -> segment.toLowerCase(Locale.ROOT))
                .filter(isMod)
                .distinct()
                .toList();
        return owners.isEmpty() ? List.of(VANILLA) : owners;
    }

    private static String[] terms(String query) {
        String trimmed = query.toLowerCase(Locale.ROOT).trim();
        return trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
    }
}
