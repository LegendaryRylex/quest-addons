package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.rylex.questaddons.client.ComponentJsonRepair;
import dev.rylex.questaddons.client.LegacyLinks;
import dev.rylex.questaddons.client.LenientJson;
import dev.rylex.questaddons.client.RecipeLinks;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RecipeLinksTest {
    private static final LegacyLinks.RecipeLookup NO_LOOKUP = (category, recipe) -> Optional.empty();

    private static JsonElement fix(String line, boolean expectOk) {
        JsonElement json =
                ComponentJsonRepair.repairLine(LenientJson.parse(line).orElseThrow());
        assertEquals(expectOk, LegacyLinks.migrate(json, NO_LOOKUP));
        return json;
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "recipe:minecraft:diamond",
                "recipe:id=minecraft:diamond&type=item",
                "recipe:id=minecraft:water&type=fluid&recipe_type=x:melting",
                "recipe:id=a:b&type=item&recipe_type=c:d&recipe_id=e:f"
            })
    void readsWhatFtbQuestsOpens(String link) {
        assertTrue(RecipeLinks.read(link).isPresent());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "recipe:id=minecraft:diamond",
                "recipe:id=minecraft:diamond&",
                "recipe:id=a&id=b",
                "recipe:id=a&&type=item",
                "recipe:minecraft:diamond&type=item",
                "Recipe:id=a&type=item"
            })
    void refusesWhatFtbQuestsCannotOpen(String link) {
        assertTrue(RecipeLinks.read(link).isEmpty());
    }

    @Test
    void bareIdReadsAsAnItem() {
        assertEquals(
                Map.of("id", "minecraft:diamond"),
                RecipeLinks.read("recipe:minecraft:diamond").orElseThrow());
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "recipe:minecraft:diamond | recipe:id=minecraft:diamond&type=item",
                "recipe:id=minecraft:diamond | recipe:id=minecraft:diamond&type=item",
                "recipe:id=minecraft:diamond&type=item& | recipe:id=minecraft:diamond&type=item",
                "Recipe: id = Minecraft:Diamond & Type = Items | recipe:id=minecraft:diamond&type=item",
                "recipe:type=fluid&id=minecraft:water | recipe:id=minecraft:water&type=fluid",
                "recipe:fluid=minecraft:water | recipe:id=minecraft:water&type=fluid",
                "recipe:item=a:b&category=c:d&recipe=e:f | recipe:id=a:b&type=item&recipe_type=c:d&recipe_id=e:f",
                "recipe:id=a:b&recipeType=c:d&recipe-id=e:f | recipe:id=a:b&type=item&recipe_type=c:d&recipe_id=e:f",
                "recipe:a:b&recipe_type=c:d | recipe:id=a:b&type=item&recipe_type=c:d",
                "recipe:id=a:b&id=x:y | recipe:id=a:b&type=item",
                "recipe:id=a:b&foo=bar | recipe:id=a:b&type=item",
                "recipe:id=a:b&type=item&recipe_id=e:f | recipe:id=a:b&type=item&recipe_id=e:f"
            })
    void canonicalisesToWhatTheEditorWrites(String link, String expected) {
        String canonical = RecipeLinks.canonical(link, Optional.empty()).orElseThrow();
        assertEquals(expected, canonical);
        assertTrue(RecipeLinks.read(canonical).isPresent());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "recipe:",
                "recipe:type=block&id=a:b",
                "recipe:id=a b",
                "recipe:id=a:b=c",
                "recipe:a:b&c:d",
                "recipe:id=a:b&recipe_type=not valid"
            })
    void reportsLinksThatCannotBeFixed(String link) {
        assertTrue(RecipeLinks.canonical(link, Optional.empty()).isEmpty());
    }

    @Test
    void missingIdComesFromTheItemHover() {
        assertEquals(
                "{\"text\":\"a\",\"hoverEvent\":{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:stone\"}},\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:id=minecraft:stone&type=item&recipe_type=minecraft:crafting\"}}",
                fix(
                                "{\"text\":\"a\",\"hoverEvent\":{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:stone\"}},\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:recipe_type=minecraft:crafting\"}}",
                                true)
                        .toString());
    }

    @Test
    void fluidLinkIgnoresTheItemHover() {
        fix(
                "{\"text\":\"a\",\"hoverEvent\":{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:bucket\"}},\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:type=fluid\"}}",
                false);
    }

    @Test
    void showRecipeActionBecomesARecipeLink() {
        assertEquals(
                "{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:id=minecraft:diamond&type=item\"}}",
                fix("{\"text\":\"a\",\"clickEvent\":{\"action\":\"Show_Recipe\",\"item\":\"minecraft:diamond\"}}", true)
                        .toString());
    }

    @Test
    void brokenRecipeLinkIsReported() {
        fix("{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:type=block&id=a:b\"}}", false);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "[\"Antimony hides inside \", {\"text\": \"Tetrahedrite\", \"color\": \"green\", \"hoverEvent\": {\"contents\": {\"text\": \"See Ore Vein diagram\"}, \"action\": \"show_text\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\":\"recipe:id=modern_industrialization:tetrahedrite_ore&type=item&recipe_type=continuum2:ore_vein_diagram&recipe_id=ftb:depths/modern_copper_tin\"}}, \", found beneath the \", {\"text\": \"Blue Tinsel Lily\", \"color\": \"dark_green\"}, \". Crush the tetrahedrite until \", {\"text\": \"Antimony Dust\", \"color\": \"gray\"}, \" comes out of it.\"]",
                "[\"\", {\"text\": \"Silk Touch\", \"color\": \"light_purple\"}, \" the ore with a \", {\"translate\": \"item.modern_industrialization.steam_mining_drill\", \"color\": \"green\", \"hoverEvent\": {\"contents\": {\"id\": \"modern_industrialization:steam_mining_drill\", \"count\": 1}, \"action\": \"show_item\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\": \"recipe:id=modern_industrialization:steam_mining_drill&type=item\"}}, \", since a plain pickaxe breaks the ore straight into \", {\"text\": \"tetrahedrite dust\", \"hoverEvent\": {\"contents\": {\"id\": \"modern_industrialization:tetrahedrite_dust\", \"count\": 1}, \"action\": \"show_item\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\": \"recipe:id=modern_industrialization:tetrahedrite_dust&type=item\"}}, \", which only the \", {\"text\": \"Electrolyzer\", \"hoverEvent\": {\"contents\": {\"id\": \"modern_industrialization:electrolyzer\", \"count\": 1}, \"action\": \"show_item\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\": \"recipe:id=modern_industrialization:electrolyzer&type=item\"}, \"color\": \"aqua\"}, \" can process into \", {\"text\": \"Antimony\", \"color\": \"gray\"}, \".\"]",
                "[\"At LV, there are 3 main ways to extract Antimony from Tetrahedrite: \", {\"text\": \"Macerating\", \"color\": \"dark_green\", \"hoverEvent\": {\"contents\": {\"translate\": \"View Macerating Recipe\"}, \"action\": \"show_text\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\": \"recipe:id=modern_industrialization:antimony_dust&type=item&recipe_type=modern_industrialization:bronze_macerator&recipe_id=ftb:ore_processing/tetrahedrite/crushed_to_dust\"}, \"underlined\": true}, \" has a 14% chance with each crushing, \", {\"text\": \"Mixing\", \"color\": \"green\", \"hoverEvent\": {\"contents\": {\"translate\": \"View Mixing Recipe\"}, \"action\": \"show_text\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\": \"recipe:id=modern_industrialization:antimony_dust&type=item&recipe_type=modern_industrialization:electric_mixer&recipe_id=ftb:ore_processing/tetrahedrite/wash\"}, \"underlined\": true}, \" has a 33% chance, and \", {\"text\": \"Centrifuge\", \"color\": \"dark_green\", \"hoverEvent\": {\"contents\": {\"translate\": \"View Centrifuging Recipe\"}, \"action\": \"show_text\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\": \"recipe:id=modern_industrialization:antimony_dust&type=item&recipe_type=modern_industrialization:centrifuge&recipe_id=ftb:modern_industrialization/centrifuge/tetrahedrite_acid_leach\"}, \"underlined\": true}, \" at 56% chance (the best at LV).\"]",
                "[\"Real \", {\"text\": \"Antimony Ore\", \"color\": \"gray\", \"hoverEvent\": {\"contents\": {\"id\": \"modern_industrialization:antimony_ore\", \"count\": 1}, \"action\": \"show_item\"}, \"clickEvent\": {\"action\": \"open_url\", \"value\": \"recipe:id=modern_industrialization:antimony_ore&type=item&recipe_type=continuum2:ore_vein_diagram&recipe_id=ftb:moon/tetrahedrite\"}, \"underlined\": true}, \" on Luna still gives far more than any of these, but that's gated until late MV.\"]"
            })
    void workingQuestLinesAreLeftAlone(String line) {
        assertEquals(JsonParser.parseString(line), fix(line, true));
    }
}
