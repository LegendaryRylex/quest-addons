package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rylex.questaddons.client.ComponentJsonRepair;
import dev.rylex.questaddons.client.FixerRules;
import dev.rylex.questaddons.client.LenientJson;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FixerRulesTest {

    private static String repair(String line, FixerRules rules) {
        return LenientJson.parse(line)
                .map(json -> ComponentJsonRepair.repairLine(json, key -> Optional.empty(), rules))
                .map(Object::toString)
                .orElse(null);
    }

    @Test
    void emptyFileKeepsShippedRules() {
        FixerRules rules = FixerRules.parse("{}");
        assertEquals(FixerRules.SHIPPED.clickValueKeys(), rules.clickValueKeys());
        assertEquals(FixerRules.SHIPPED.recipeActions(), rules.recipeActions());
        assertTrue(rules.replacements().isEmpty());
        assertTrue(rules.problems().isEmpty());
    }

    @Test
    void literalReplacementIgnoresRegexCharacters() {
        FixerRules rules = FixerRules.parse("{\"replacements\":[{\"find\":\"a.b\",\"replace\":\"$1\"}]}");
        assertEquals("x$1y axb", rules.replace("xa.by axb"));
    }

    @Test
    void regexReplacementUsesGroups() {
        FixerRules rules = FixerRules.parse(
                "{\"replacements\":[{\"find\":\"(\\\\d+)x\",\"replace\":\"$1 times\",\"regex\":true}]}");
        assertEquals("3 times", rules.replace("3x"));
    }

    @Test
    void badRulesAreReportedAndSkipped() {
        FixerRules rules = FixerRules.parse("{\"replacements\":[{\"find\":\"(\",\"replace\":\"\",\"regex\":true},"
                + "{\"find\":\"\",\"replace\":\"a\"}],\"click_value_keys\":[]}");
        assertTrue(rules.replacements().isEmpty());
        assertEquals(3, rules.problems().size());
        assertEquals(FixerRules.SHIPPED.clickValueKeys(), rules.clickValueKeys());
    }

    @Test
    void brokenFileFallsBackToShippedRules() {
        FixerRules rules = FixerRules.parse("[1,");
        assertEquals(1, rules.problems().size());
        assertEquals(FixerRules.SHIPPED.clickValueKeys(), rules.clickValueKeys());
    }

    @Test
    void addedClickValueKeyBecomesValue() {
        FixerRules rules = FixerRules.parse("{\"click_value_keys\":{\"add\":[\"link\"]}}");
        assertEquals(
                "{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"https://x.y\"}}",
                repair("{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"link\":\"https://x.y\"}}", rules));
    }

    @Test
    void removedClickValueKeyIsLeftAlone() {
        FixerRules rules = FixerRules.parse("{\"click_value_keys\":{\"remove\":[\"url\"]}}");
        assertFalse(rules.clickValueKeys().contains("url"));
        assertFalse(repair("{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"url\":\"https://x.y\"}}", rules)
                .contains("\"value\""));
    }

    @Test
    void addedRecipeActionBecomesRecipeLink() {
        FixerRules rules = FixerRules.parse("{\"recipe_actions\":{\"add\":[\"JEI\"]}}");
        assertTrue(rules.recipeActions().contains("jei"));
        assertTrue(repair("{\"text\":\"a\",\"clickEvent\":{\"action\":\"jei\",\"value\":\"minecraft:stone\"}}", rules)
                .contains("\"action\":\"open_url\""));
    }
}
