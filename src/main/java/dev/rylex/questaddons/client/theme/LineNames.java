package dev.rylex.questaddons.client.theme;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

final class LineNames {
    static final String FOLDER = "textures/gui/lines";
    static final Set<String> FULL_COLOUR = Set.of(
            "conveyor",
            "copper_pipe",
            "ice",
            "lava",
            "redstone",
            "sculk",
            "starfield",
            "vine",
            "void_beam",
            "water",
            "xp_orbs");

    private LineNames() {}

    static String id(String path) {
        return path.substring(FOLDER.length() + 1, path.length() - ".png".length());
    }

    static String title(String id) {
        return Arrays.stream(id.split("[_/]+"))
                .filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }
}
