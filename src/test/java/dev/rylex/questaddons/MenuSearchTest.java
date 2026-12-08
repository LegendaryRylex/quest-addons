package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rylex.questaddons.client.MenuSearch;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MenuSearchTest {
    private static final List<String> JEI = List.of("jei", "justenoughitems");

    @Test
    void plainTextIsLeftToTheMenu() {
        assertFalse(MenuSearch.hasModTerm("toggle overlay"));
        assertFalse(MenuSearch.hasModTerm(null));
    }

    @Test
    void anAtTermIsAModSearch() {
        assertTrue(MenuSearch.hasModTerm("toggle @jei"));
        assertTrue(MenuSearch.hasModTerm("@"));
    }

    @Test
    void matchesTheModIdOrItsName() {
        assertTrue(MenuSearch.matches("Toggle Overlay", JEI, "@jei"));
        assertTrue(MenuSearch.matches("Toggle Overlay", JEI, "@JustEnough"));
        assertFalse(MenuSearch.matches("Toggle Overlay", JEI, "@create"));
    }

    @Test
    void combinesTheModWithTheRestOfTheQuery() {
        assertTrue(MenuSearch.matches("Toggle Overlay", JEI, "@jei toggle over"));
        assertTrue(MenuSearch.matches("Toggle Overlay", JEI, "overlay @jei"));
        assertFalse(MenuSearch.matches("Toggle Overlay", JEI, "@jei bookmark"));
    }

    @Test
    void aBareAtMatchesEveryMod() {
        assertTrue(MenuSearch.matches("Toggle Overlay", JEI, "@"));
    }

    @Test
    void findsTheModInAKeybindsNameOrCategory() {
        Set<String> mods = Set.of("minecraft", "jei", "questaddons", "create");
        assertEquals(
                List.of("jei"),
                MenuSearch.keybindOwners("key.jei.toggleOverlay", "key.categories.jei", mods::contains));
        assertEquals(
                List.of("create", "questaddons"),
                MenuSearch.keybindOwners("key.create.toggle", "key.categories.questaddons", mods::contains));
    }

    @Test
    void aKeybindWithNoModIsVanilla() {
        assertEquals(
                List.of("minecraft"),
                MenuSearch.keybindOwners("key.jump", "key.categories.movement", Set.of("jei")::contains));
    }
}
