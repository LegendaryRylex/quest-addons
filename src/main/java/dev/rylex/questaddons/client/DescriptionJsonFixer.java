package dev.rylex.questaddons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.ftb.mods.ftbquests.util.component.ContentTypes;
import dev.rylex.questaddons.compat.jei.JeiCompat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.core.HolderLookup;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.apache.commons.lang3.text.translate.UnicodeUnescaper;

public final class DescriptionJsonFixer {
    private static final UnicodeUnescaper UNESCAPER = new UnicodeUnescaper();

    private DescriptionJsonFixer() {}

    /** Line numbers in {@code unfixable} are 1-based. */
    public record Result(
            String text,
            int fixed,
            List<Integer> unfixable,
            List<String> kinds,
            int droppedEvents,
            int mergedTexts,
            List<String> missingRecipes,
            List<String> ruleProblems) {}

    private static final Pattern COLOUR_CODE = Pattern.compile("[&§][0-9a-fk-orA-FK-OR#]");
    private static final Pattern QUOTE_VARIANT = Pattern.compile("['‘’“”]");

    public static Result fix(String text, HolderLookup.Provider provider) {
        return fix(text, provider, FixerRules.load());
    }

    public static Result fix(String text, HolderLookup.Provider provider, FixerRules rules) {
        String[] original = text.split("\n", -1);
        String[] lines = original.clone();
        List<Integer> unfixable = new ArrayList<>();
        Set<String> kinds = new LinkedHashSet<>();
        List<String> missing = new ArrayList<>();
        ComponentJsonRepair.resetCounts();
        for (int i = 0; i < lines.length; i++) {
            String raw = rules.replace(lines[i]);
            if (!raw.equals(lines[i])) {
                lines[i] = raw;
                kinds.add("pack_rules");
            }
            String line = raw.trim();
            String indent = raw.substring(0, raw.length() - raw.stripLeading().length());
            String tail = raw.substring(raw.stripTrailing().length());
            int droppedBefore = ComponentJsonRepair.droppedEvents();
            int mergedBefore = ComponentJsonRepair.mergedTexts();
            if (ComponentJsonRepair.isCustomLine(line)) {
                Optional<JsonElement> repaired = LenientJson.parse(line).filter(json -> parsesCustom(json, provider));
                if (repaired.isEmpty()) {
                    unfixable.add(i + 1);
                } else if (strict(line).filter(repaired.get()::equals).isEmpty()) {
                    lines[i] = indent + repaired.get() + tail;
                    kinds.add("formatting");
                }
                continue;
            }
            if (!ComponentJsonRepair.looksLikeComponent(line)) {
                continue;
            }
            Optional<JsonElement> repaired = LenientJson.parse(line)
                    .map(json -> ComponentJsonRepair.repairLine(json, DescriptionJsonFixer::name, rules))
                    .filter(json -> LegacyLinks.migrate(json, (category, recipeId) -> {
                        Optional<LegacyLinks.Output> output = recipeOutput(category, recipeId);
                        if (output.isEmpty()) {
                            missing.add(recipeId);
                        }
                        return output;
                    }))
                    .filter(json -> parses(json, provider));
            if (repaired.isEmpty()) {
                unfixable.add(i + 1);
            } else {
                String spaced = spaced(line, repaired.get(), provider);
                if (!spaced.equals(line)) {
                    lines[i] = indent + spaced + tail;
                    kinds.add(kind(
                            line,
                            ComponentJsonRepair.droppedEvents() - droppedBefore,
                            ComponentJsonRepair.mergedTexts() - mergedBefore));
                }
            }
        }
        int fixed = 0;
        for (int i = 0; i < lines.length; i++) {
            if (!lines[i].equals(original[i]) && !unfixable.contains(i + 1)) {
                fixed++;
            }
        }
        return new Result(
                String.join("\n", lines),
                fixed,
                List.copyOf(unfixable),
                List.copyOf(kinds),
                ComponentJsonRepair.droppedEvents(),
                ComponentJsonRepair.mergedTexts(),
                List.copyOf(missing),
                rules.problems());
    }

    private static String kind(String before, int dropped, int merged) {
        if (dropped > 0) {
            return "events";
        }
        if (merged > 0) {
            return "merged";
        }
        if (COLOUR_CODE.matcher(before).find()) {
            return "colour_codes";
        }
        if (QUOTE_VARIANT.matcher(before).find()) {
            return "quotes";
        }
        if (before.chars().filter(c -> c == '{' || c == '[').count()
                != before.chars().filter(c -> c == '}' || c == ']').count()) {
            return "brackets";
        }
        return "formatting";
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

    private static Optional<LegacyLinks.Output> recipeOutput(String category, String recipeId) {
        return JeiCompat.isLoaded() ? JeiCompat.recipeOutput(category, recipeId) : Optional.empty();
    }

    private static boolean parsesCustom(JsonElement json, HolderLookup.Provider provider) {
        return ContentTypes.CODEC
                .parse(provider.createSerializationContext(JsonOps.INSTANCE), json)
                .isSuccess();
    }

    private static boolean parses(JsonElement json, HolderLookup.Provider provider) {
        try {
            return Component.Serializer.fromJson(json, provider) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
