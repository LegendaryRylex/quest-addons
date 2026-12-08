package dev.rylex.questaddons.client.review;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

final class ReviewFiles {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Quest Review writer");
        thread.setDaemon(true);
        return thread;
    });

    private ReviewFiles() {}

    static Path folder() {
        return FMLPaths.GAMEDIR.get().resolve("local").resolve("packkit");
    }

    static long sessionStamp() {
        try {
            return Files.getLastModifiedTime(folder().resolve("cycle.json")).toMillis();
        } catch (IOException e) {
            return -1L;
        }
    }

    static Optional<ReviewSession> readSession() {
        try {
            return ReviewSession.parse(Files.readString(folder().resolve("cycle.json")));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    static Optional<JsonObject> readState() {
        try {
            JsonElement root = JsonParser.parseString(Files.readString(folder().resolve("cycle-state.json")));
            return root.isJsonObject() ? Optional.of(root.getAsJsonObject()) : Optional.empty();
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    static void writeState(JsonObject state) {
        write("cycle-state.json", state);
    }

    static void writeSession(JsonObject session) {
        write("cycle.json", session);
    }

    static void deleteSession() {
        WRITER.execute(() -> {
            try {
                Files.deleteIfExists(folder().resolve("cycle.json"));
            } catch (IOException e) {
                LOGGER.warn("Could not remove the finished review", e);
            }
        });
    }

    static void writeController(String name) {
        JsonObject controller = new JsonObject();
        controller.addProperty("protocol", ReviewSession.PROTOCOL);
        controller.addProperty("controller", name);
        controller.addProperty("pid", ProcessHandle.current().pid());
        write("cycle-controller.json", controller);
    }

    private static void write(String name, JsonObject body) {
        String text = body.toString();
        WRITER.execute(() -> {
            Path target = folder().resolve(name);
            Path temp = folder().resolve(name + ".tmp");
            try {
                Files.createDirectories(folder());
                Files.writeString(temp, text);
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                LOGGER.warn("Could not write {}", target, e);
            }
        });
    }
}
