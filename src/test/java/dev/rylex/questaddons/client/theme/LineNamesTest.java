package dev.rylex.questaddons.client.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class LineNamesTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/questaddons");

    private static Set<String> shipped() throws IOException {
        try (Stream<Path> files = Files.list(ASSETS.resolve(LineNames.FOLDER))) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".png"))
                    .map(name -> LineNames.id(LineNames.FOLDER + "/" + name))
                    .collect(Collectors.toSet());
        }
    }

    @Test
    void everyShippedLineHasAName() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));
        for (String id : shipped()) {
            assertTrue(lang.contains("\"questaddons.theme.line." + id + "\""), id);
        }
    }

    @Test
    void everyFullColourLineIsShipped() throws IOException {
        assertTrue(shipped().containsAll(LineNames.FULL_COLOUR));
    }

    @Test
    void unnamedLinesReadAsTitles() {
        assertEquals("Copper Pipe", LineNames.title("copper_pipe"));
        assertEquals("Pack Slime", LineNames.title("pack/slime"));
    }
}
