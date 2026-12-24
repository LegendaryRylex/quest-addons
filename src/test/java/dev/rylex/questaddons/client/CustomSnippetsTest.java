package dev.rylex.questaddons.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CustomSnippetsTest {
    private static final SnippetBind ALT_N = new SnippetBind("key.keyboard.n", false, false, true);

    private static final List<ReservedBind> SHORTCUTS = CustomSnippets.editorShortcuts(false);

    @TempDir
    Path dir;

    @Test
    void entriesSurviveARoundTrip() {
        List<CustomSnippet> entries = List.of(
                new CustomSnippet("Warn", "&cWarning&r \"quoted\"\nsecond line", null),
                new CustomSnippet("All", "&a", new SnippetBind("key.keyboard.g", true, true, true)),
                new CustomSnippet("Function", "x", new SnippetBind("key.keyboard.f5", false, false, false)));

        assertEquals(entries, CustomSnippets.parse(CustomSnippets.toJson(entries)));
    }

    @Test
    void aMissingFileIsCreatedWithNoteAndTip() throws IOException {
        Path file = dir.resolve("questaddons").resolve("custom_snippets.json");

        CustomSnippets.Loaded loaded = CustomSnippets.load(file);

        assertFalse(loaded.unreadable());
        assertEquals(
                List.of(
                        new CustomSnippet("Note", "&eNote&r: ", ALT_N),
                        new CustomSnippet("Tip", "&7&o", new SnippetBind("key.keyboard.period", false, false, true))),
                loaded.entries());
        assertTrue(Files.readString(file).contains("\"&eNote&r: \""));
        assertEquals(loaded, CustomSnippets.load(file));
    }

    @Test
    void anEmptiedListIsNotSeededAgain() throws IOException {
        Path file = dir.resolve("custom_snippets.json");
        CustomSnippets.save(file, List.of());

        assertEquals(new CustomSnippets.Loaded(List.of(), null), CustomSnippets.load(file));
    }

    @Test
    void aMalformedFileGivesNoEntriesAndStaysAsItWas() throws IOException {
        Path file = dir.resolve("custom_snippets.json");
        for (String broken : List.of(
                "",
                "{\"entries\":[",
                "[]",
                "{\"entries\":{}}",
                "{\"entries\":[{\"name\":\"No text\"}]}",
                "{\"entries\":[{\"name\":\"A\",\"text\":\"b\",\"key\":\"key.keyboard.n\",\"modifiers\":[\"meta\"]}]}")) {
            Files.writeString(file, broken);

            CustomSnippets.Loaded loaded = CustomSnippets.load(file);

            assertTrue(loaded.unreadable(), broken);
            assertEquals(List.of(), loaded.entries(), broken);
            assertEquals(broken, Files.readString(file));
        }
        assertThrows(JsonParseException.class, () -> CustomSnippets.parse("{}"));
    }

    @Test
    void aBindNeedsCtrlOrAltOrAFunctionKey() {
        assertEquals(
                Optional.of(CustomSnippets.BindProblem.NEEDS_MODIFIER),
                problem(new SnippetBind("key.keyboard.a", false, false, false)));
        assertEquals(
                Optional.of(CustomSnippets.BindProblem.NEEDS_MODIFIER),
                problem(new SnippetBind("key.keyboard.a", false, true, false)));
        assertEquals(
                Optional.of(CustomSnippets.BindProblem.NEEDS_MODIFIER),
                problem(new SnippetBind("key.keyboard.f25", false, false, false)));
        assertEquals(Optional.empty(), problem(new SnippetBind("key.keyboard.a", false, false, true)));
        assertEquals(Optional.empty(), problem(new SnippetBind("key.keyboard.g", true, false, false)));
        assertEquals(Optional.empty(), problem(new SnippetBind("key.keyboard.f5", false, false, false)));
        assertEquals(Optional.empty(), problem(new SnippetBind("key.keyboard.f24", false, false, false)));
        assertEquals(Optional.empty(), problem(null));
    }

    @Test
    void anotherEntrysBindIsRejected() {
        assertEquals(Optional.of(CustomSnippets.BindProblem.TAKEN), problem(ALT_N));
    }

    @Test
    void aBindMatchesOnlyItsExactModifiers() {
        assertEquals(
                Optional.of("Note"),
                CustomSnippets.match(CustomSnippets.SEEDED, SHORTCUTS, ALT_N).map(CustomSnippet::name));
        for (SnippetBind other : List.of(
                new SnippetBind("key.keyboard.n", false, false, false),
                new SnippetBind("key.keyboard.n", true, false, true),
                new SnippetBind("key.keyboard.n", false, true, true),
                new SnippetBind("key.keyboard.n", true, false, false),
                new SnippetBind("key.keyboard.m", false, false, true))) {
            assertEquals(
                    Optional.empty(), CustomSnippets.match(CustomSnippets.SEEDED, SHORTCUTS, other), other.toString());
        }
    }

    @Test
    void aHandWrittenBareKeyNeverFires() {
        SnippetBind bare = new SnippetBind("key.keyboard.a", false, false, false);

        assertEquals(
                Optional.empty(), CustomSnippets.match(List.of(new CustomSnippet("A", "a", bare)), SHORTCUTS, bare));
    }

    @Test
    void theTextBoxAndEditorShortcutsAreReserved() {
        for (SnippetBind taken : List.of(
                bind("a", true, false, false),
                bind("c", true, false, false),
                bind("v", true, false, false),
                bind("x", true, false, false),
                bind("z", true, false, false),
                bind("y", true, false, false),
                bind("z", true, true, false),
                bind("z", true, false, true),
                bind("b", false, false, true),
                bind("j", false, true, true),
                bind("enter", true, true, false),
                bind("escape", true, false, false))) {
            assertEquals(Optional.of(CustomSnippets.BindProblem.RESERVED), problem(taken), taken.toString());
        }
        for (SnippetBind free : List.of(
                bind("c", true, true, false),
                bind("c", false, false, true),
                bind("b", true, false, false),
                bind("enter", true, false, false))) {
            assertEquals(Optional.empty(), problem(free), free.toString());
        }
        assertEquals(
                Optional.of(CustomSnippets.BindProblem.RESERVED),
                CustomSnippets.bindProblem(
                        List.of(), CustomSnippets.editorShortcuts(true), bind("b", true, false, false)));
    }

    @Test
    void aLiveHotkeyWithAModifierIgnoresExtraOnesAndABareOneDoesNot() {
        SnippetBind shiftedAltK = bind("k", false, true, true);
        SnippetBind ctrlF5 = bind("f5", true, false, false);

        assertTrue(CustomSnippets.reserved(
                List.of(ReservedBind.atLeast("key.keyboard.k", false, false, true)), shiftedAltK));
        assertFalse(
                CustomSnippets.reserved(List.of(ReservedBind.exactly("key.keyboard.f5", false, false, false)), ctrlF5));
        assertTrue(CustomSnippets.reserved(
                List.of(ReservedBind.exactly("key.keyboard.f5", false, false, false)),
                bind("f5", false, false, false)));
    }

    @Test
    void aReservedBindFromTheFileIsKeptButNeverFires() {
        SnippetBind ctrlC = bind("c", true, false, false);
        List<CustomSnippet> entries =
                CustomSnippets.parse(CustomSnippets.toJson(List.of(new CustomSnippet("C", "c", ctrlC))));

        assertEquals(ctrlC, entries.getFirst().bind());
        assertEquals(Optional.empty(), CustomSnippets.match(entries, SHORTCUTS, ctrlC));
    }

    @Test
    void theSuggestedNameDropsFormatCodesAndIsCut() {
        assertEquals("Note:", CustomSnippets.defaultName("&eNote&r: "));
        assertEquals("Hex and more", CustomSnippets.defaultName("  &#ff0000Hex\nand &lmore  "));
        assertEquals("Fish \\& chips", CustomSnippets.defaultName("Fish \\& chips"));
        assertEquals("abcdefghijklmnopqrstuvw", CustomSnippets.defaultName("abcdefghijklmnopqrstuvw xyz"));
        assertEquals("", CustomSnippets.defaultName("&7&o"));
    }

    private static SnippetBind bind(String key, boolean ctrl, boolean shift, boolean alt) {
        return new SnippetBind("key.keyboard." + key, ctrl, shift, alt);
    }

    private static Optional<CustomSnippets.BindProblem> problem(SnippetBind bind) {
        return CustomSnippets.bindProblem(CustomSnippets.SEEDED, SHORTCUTS, bind);
    }
}
