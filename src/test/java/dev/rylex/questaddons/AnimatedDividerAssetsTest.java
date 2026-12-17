package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class AnimatedDividerAssetsTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/questaddons");
    private static final Path TEXTURES = ASSETS.resolve("textures/gui/dividers");
    private static final String META = ".png.mcmeta";

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    @Test
    void everyPartFitsInsideOneFrame() throws IOException {
        List<String> animated;
        try (Stream<Path> files = Files.list(TEXTURES)) {
            animated = files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(META))
                    .map(name -> name.substring(0, name.length() - META.length()))
                    .toList();
        }
        assertTrue(animated.size() >= 8, "animated dividers: " + animated);
        for (String id : animated) {
            JsonObject animation = json(TEXTURES.resolve(id + META)).getAsJsonObject("animation");
            int width = animation.get("width").getAsInt();
            int height = animation.get("height").getAsInt();
            BufferedImage sheet = ImageIO.read(TEXTURES.resolve(id + ".png").toFile());
            assertEquals(width, sheet.getWidth(), id);
            assertEquals(0, sheet.getHeight() % height, id);
            assertTrue(sheet.getHeight() > height, id);
            JsonArray frames = animation.getAsJsonArray("frames");
            assertEquals(sheet.getHeight() / height - 1, frames.size(), id);
            assertFalse(frames.contains(new JsonPrimitive(0)), id + " plays its still frame");
            JsonObject design = json(ASSETS.resolve("questaddons/dividers/" + id + ".json"));
            for (String name : List.of("ruler", "middle", "section")) {
                JsonObject part = design.getAsJsonObject(name);
                assertTrue(part.get("x").getAsInt() + part.get("width").getAsInt() <= width, id + " " + name);
                assertTrue(part.get("y").getAsInt() + part.get("height").getAsInt() <= height, id + " " + name);
            }
        }
    }
}
