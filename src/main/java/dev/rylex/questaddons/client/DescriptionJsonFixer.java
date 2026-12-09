package dev.rylex.questaddons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.core.HolderLookup;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ComponentSerialization;
import org.apache.commons.lang3.text.translate.UnicodeUnescaper;

public final class DescriptionJsonFixer {
    private static final UnicodeUnescaper UNESCAPER = new UnicodeUnescaper();
    private static final int EXCERPT_LENGTH = 20;
    private static final Pattern LEGACY_CODE = Pattern.compile("[&§](#[0-9a-fA-F]{6}|[0-9a-fk-orA-FK-OR])");

    private DescriptionJsonFixer() {}

    /** Line numbers in {@code unfixable} are 1-based; {@code categories} are lang key suffixes. */
    public record Result(
            String text,
            int fixed,
            List<Unfixable> unfixable,
            List<String> categories,
            int droppedEvents,
            int mergedTexts,
            List<String> ruleProblems) {}

    public record Unfixable(int line, String excerpt) {}

    public static Result fix(String text, HolderLookup.Provider provider) {
        return fix(text, provider, FixerRules.load());
    }

    public static Result fix(String text, HolderLookup.Provider provider, FixerRules rules) {
        String[] original = text.split("\n", -1);
        String[] lines = original.clone();
        List<Unfixable> unfixable = new ArrayList<>();
        Set<String> categories = new LinkedHashSet<>();
        ComponentJsonRepair.resetCounts();
        for (int i = 0; i < lines.length; i++) {
            String raw = rules.replace(lines[i]);
            if (!raw.equals(lines[i])) {
                lines[i] = raw;
                categories.add("pack_rules");
            }
            String line = raw.trim();
            if (!ComponentJsonRepair.looksLikeComponent(line)) {
                continue;
            }
            int indent = lines[i].indexOf(line);
            String lead = lines[i].substring(0, indent);
            String trail = lines[i].substring(indent + line.length());
            Optional<JsonElement> repaired = LenientJson.parse(line)
                    .map(json -> ComponentJsonRepair.repairLine(json, DescriptionJsonFixer::name, rules))
                    .filter(json -> parses(json, provider));
            if (repaired.isEmpty()) {
                unfixable.add(new Unfixable(i + 1, excerpt(line)));
            } else {
                String spaced = spaced(line, repaired.get(), provider);
                if (!spaced.equals(line)) {
                    lines[i] = lead + spaced + trail;
                    categories.add(category(line));
                }
            }
        }
        Set<Integer> unfixableLines = new HashSet<>();
        unfixable.forEach(entry -> unfixableLines.add(entry.line()));
        int fixed = 0;
        for (int i = 0; i < lines.length; i++) {
            if (!lines[i].equals(original[i]) && !unfixableLines.contains(i + 1)) {
                fixed++;
            }
        }
        return new Result(
                String.join("\n", lines),
                fixed,
                List.copyOf(unfixable),
                List.copyOf(categories),
                ComponentJsonRepair.droppedEvents(),
                ComponentJsonRepair.mergedTexts(),
                rules.problems());
    }

    private static String excerpt(String line) {
        return line.length() <= EXCERPT_LENGTH ? line : line.substring(0, EXCERPT_LENGTH) + "…";
    }

    private static String category(String line) {
        if (LEGACY_CODE.matcher(line).find()) {
            return "colour_codes";
        }
        if (line.contains("clickEvent") || line.contains("hoverEvent")) {
            return "old_events";
        }
        return strict(line).isEmpty() ? "syntax" : "structure";
    }

    private static String spaced(String line, JsonElement repaired, HolderLookup.Provider provider) {
        if (alreadyWorks(line, repaired, provider)) {
            String respaced = JsonSpacing.spaced(line);
            if (strict(respaced).filter(repaired::equals).isPresent()) {
                return respaced;
            }
        }
        return JsonSpacing.spaced(repaired.toString());
    }

    private static Optional<JsonElement> strict(String line) {
        try {
            return Optional.of(JsonParser.parseString(UNESCAPER.translate(line)));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static boolean alreadyWorks(String line, JsonElement repaired, HolderLookup.Provider provider) {
        boolean bracketed =
                (line.startsWith("[") && line.endsWith("]")) || (line.startsWith("{") && line.endsWith("}"));
        return bracketed
                && strict(line)
                        .filter(current -> current.equals(repaired) && parses(current, provider))
                        .isPresent();
    }

    private static Optional<String> name(String key) {
        Language language = Language.getInstance();
        return language.has(key) ? Optional.of(language.getOrDefault(key)) : Optional.empty();
    }

    private static boolean parses(JsonElement json, HolderLookup.Provider provider) {
        try {
            return ComponentSerialization.CODEC
                    .parse(provider.createSerializationContext(JsonOps.INSTANCE), json)
                    .isSuccess();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
