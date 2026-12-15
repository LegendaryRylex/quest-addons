package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.rylex.questaddons.client.JsonRemover;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JsonRemoverTest {
    private static final JsonRemover.Names NAMES = new JsonRemover.Names(
            key -> Optional.ofNullable(
                    Map.of("item.minecraft.bone_meal", "Bone Meal").get(key)),
            key -> key.equals("key.jump") ? "Space" : key);

    private static String plain(String line) {
        return JsonRemover.toLegacy(line, NAMES).orElse(null);
    }

    @Test
    void keepsColoursAndDropsEvents() {
        String line = "[\"\", \"Crops and saplings in front of a \", {\"text\": \"Plant Fertilizer\", \"color\":"
                + " \"dark_aqua\"}, \" get \", {\"text\": \"Bone Meal\", \"hover_event\": {\"action\": \"show_item\","
                + " \"id\": \"minecraft:bone_meal\", \"count\": 1}}, \" or \", {\"text\": \"\", \"hover_event\":"
                + " {\"action\": \"show_item\", \"id\": \"industrialforegoing:fertilizer\", \"count\": 1}, \"extra\":"
                + " [{\"text\": \"Fertilizer\", \"color\": \"green\"}]}, \" from it to grow faster.\"]";
        assertEquals(
                "Crops and saplings in front of a &3Plant Fertilizer&r get Bone Meal or &aFertilizer&r from it to"
                        + " grow faster.",
                plain(line));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "[{\"text\":\"a\",\"color\":\"red\",\"bold\":true},{\"text\":\"b\"}]|&c&lab",
                "[\"\",{\"text\":\"a\",\"color\":\"red\",\"bold\":true},{\"text\":\"b\",\"color\":\"red\"}]|&c&la&r&cb",
                "[\"\",{\"text\":\"a\",\"color\":\"red\"},{\"text\":\"b\",\"color\":\"red\",\"italic\":true}]|&ca&ob",
                "{\"text\":\"a\",\"color\":\"red\",\"extra\":[{\"text\":\"b\",\"color\":\"#ff8800\"}]}|&ca&#FF8800b",
                "{\"text\":\"a\",\"bold\":true,\"extra\":[{\"text\":\"b\",\"bold\":false}]}|&la&rb",
                "[\"\",{\"text\":\"Tom & Jerry\"}]|Tom \\& Jerry",
                "[\"\",{\"text\":\"{image:minecraft:textures/item/apple.png width:8 height:8} x\"}]"
                        + "|{image:minecraft:textures/item/apple.png width:8 height:8} x",
                "[\"\",{\"text\":\"a {b}\"}]|a \\{b}",
                "[\"Press \",{\"keybind\":\"key.jump\",\"color\":\"gold\"}]|Press &6Space",
                "[\"\",{\"translate\":\"item.minecraft.bone_meal\",\"color\":\"green\"}]|&a{item.minecraft.bone_meal}",
                "[\"\",{\"translate\":\"missing.key\",\"fallback\":\"Thing\"}]|Thing",
                "{text:'a',color:'gold'}|&6a"
            })
    void convertsStyles(String line, String expected) {
        assertEquals(expected, plain(line));
    }

    @Test
    void onlyTouchesLinesInTheSelection() {
        String text = "[\"a\"]\nplain\n[\"\",{\"text\":\"b\",\"color\":\"red\"}]\n[\"c\"]";
        JsonRemover.Result result = JsonRemover.remove(text, 8, 14, NAMES);
        assertEquals("[\"a\"]\nplain\n&cb\n[\"c\"]", result.text());
        assertEquals(1, result.removed());
        assertEquals(List.of(), result.unreadable());
    }

    @Test
    void cursorLineWithoutSelection() {
        JsonRemover.Result result = JsonRemover.remove("x\n  [\"a\"]  ", 4, 4, NAMES);
        assertEquals("x\n  a  ", result.text());
    }
}
