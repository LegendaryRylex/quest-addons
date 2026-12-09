package dev.rylex.questaddons.client.review;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

public final class ReviewController {
    public static final String NAME = "questaddons";
    private static final String TALIA = "talia_companion";
    private static final int POLL_TICKS = 20;

    @Nullable
    private static ReviewSession session;

    @Nullable
    private static ReviewTimeline timeline;

    private static long stamp = Long.MIN_VALUE;
    private static int poll;
    private static long lastNanos;
    private static boolean needsOpen;
    private static String published = "";

    @Nullable
    private static String finishedId;

    static boolean pinned;
    static boolean listOpen;
    static boolean confirmStop;
    static boolean editingDelay;
    static int listScroll;

    private ReviewController() {}

    public static boolean enabled() {
        return !ModList.get().isLoaded(TALIA);
    }

    static boolean active() {
        return session != null && timeline != null && !timeline.ended();
    }

    @Nullable
    static ReviewSession session() {
        return session;
    }

    @Nullable
    static ReviewTimeline timeline() {
        return timeline;
    }

    @Nullable
    static ReviewSession.Entry current() {
        return active() ? session.quests().get(timeline.index()) : null;
    }

    static void tick(Minecraft minecraft) {
        if (++poll >= POLL_TICKS) {
            poll = 0;
            reload();
        }
        if (!active()) {
            lastNanos = 0L;
            return;
        }
        long now = System.nanoTime();
        long elapsed = lastNanos == 0L ? 0L : (now - lastNanos) / 1_000_000L;
        lastNanos = now;
        if (minecraft.screen == null) {
            handleWorldKeys();
        }
        boolean open = QuestBook.isOpen(minecraft.screen);
        if (needsOpen && (minecraft.screen == null || open)) {
            openCurrent();
            open = QuestBook.isOpen(minecraft.screen);
        }
        if (active() && timeline.tick(elapsed, open && !needsOpen)) {
            moved();
        }
        publish(QuestBook.isOpen(minecraft.screen));
    }

    private static void handleWorldKeys() {
        boolean wake = false;
        while (ReviewKeys.RESUME.consumeClick()) {
            timeline.resume();
            wake = true;
        }
        while (ReviewKeys.PAUSE.consumeClick()) {
            timeline.pause();
        }
        while (ReviewKeys.NEXT.consumeClick()) {
            timeline.next();
            wake = true;
        }
        while (ReviewKeys.PREVIOUS.consumeClick()) {
            timeline.previous();
            wake = true;
        }
        if (timeline.ended()) {
            finish("done");
        } else if (wake) {
            needsOpen = true;
        }
    }

    static void pause() {
        if (active()) {
            timeline.pause();
        }
    }

    static void resume() {
        if (active()) {
            timeline.resume();
        }
    }

    static void togglePause() {
        if (active()) {
            if (timeline.paused()) {
                timeline.resume();
            } else {
                timeline.pause();
            }
        }
    }

    static void next() {
        if (active()) {
            timeline.next();
            moved();
        }
    }

    static void previous() {
        if (active() && timeline.previous()) {
            moved();
        }
    }

    static void jump(int index) {
        if (active() && timeline.jump(index)) {
            moved();
        }
    }

    static void changeDelay(double seconds) {
        if (active()) {
            timeline.setDelay(Math.round((timeline.delaySeconds() + seconds) * 10.0) / 10.0);
        }
    }

    static void startLocal(List<ReviewSession.Entry> quests, double delay) {
        if (quests.isEmpty()) {
            return;
        }
        if (active()) {
            finish("stopped");
        }
        String id = String.format(Locale.ROOT, "client-%x", System.currentTimeMillis());
        ReviewSession made = new ReviewSession(id, delay, false, true, List.copyOf(quests));
        ReviewFiles.writeSession(json(made));
        begin(made);
    }

    private static JsonObject json(ReviewSession made) {
        JsonObject out = new JsonObject();
        out.addProperty("protocol", ReviewSession.PROTOCOL);
        out.addProperty("id", made.id());
        out.addProperty("source", ReviewSession.CLIENT);
        JsonArray quests = new JsonArray();
        for (ReviewSession.Entry entry : made.quests()) {
            JsonObject quest = new JsonObject();
            quest.addProperty("quest", entry.quest());
            quest.addProperty("chapter", entry.chapter());
            quest.addProperty("title", entry.title());
            quest.add("changed", new JsonArray());
            quests.add(quest);
        }
        out.add("quests", quests);
        out.addProperty("index", -1);
        out.add("shown", JsonNull.INSTANCE);
        out.addProperty("done", false);
        out.addProperty("delay", made.delay());
        JsonObject keys = new JsonObject();
        keys.addProperty("pause", keyName(ReviewKeys.PAUSE));
        keys.addProperty("resume", keyName(ReviewKeys.RESUME));
        keys.addProperty("next", keyName(ReviewKeys.NEXT));
        out.add("keys", keys);
        out.addProperty("pid", ProcessHandle.current().pid());
        out.addProperty("started", Instant.now().toString());
        out.addProperty("controller", NAME);
        return out;
    }

    private static String keyName(KeyMapping mapping) {
        return mapping.isUnbound() ? "" : mapping.getTranslatedKeyMessage().getString();
    }

    static void stop() {
        if (active()) {
            finish("stopped");
        }
    }

    private static void moved() {
        confirmStop = false;
        if (timeline.ended()) {
            finish("done");
            return;
        }
        needsOpen = true;
        Minecraft minecraft = Minecraft.getInstance();
        if (QuestBook.isOpen(minecraft.screen)) {
            openCurrent();
        }
    }

    private static void openCurrent() {
        for (int guard = 0; active() && guard <= timeline.size(); guard++) {
            QuestBook.Opened opened = QuestBook.open(current().quest());
            if (opened == QuestBook.Opened.NOT_READY) {
                return;
            }
            if (opened == QuestBook.Opened.SHOWN) {
                needsOpen = false;
                keepListOnCurrent();
                return;
            }
            if (!timeline.next() || timeline.ended()) {
                finish("done");
                return;
            }
        }
    }

    private static void keepListOnCurrent() {
        int index = timeline.index();
        if (index < listScroll) {
            listScroll = index;
        } else if (index >= listScroll + ReviewOverlay.MAX_ROWS) {
            listScroll = index - ReviewOverlay.MAX_ROWS + 1;
        }
    }

    private static void reload() {
        long found = ReviewFiles.sessionStamp();
        if (found == stamp) {
            return;
        }
        stamp = found;
        Optional<ReviewSession> next = found < 0L ? Optional.empty() : ReviewFiles.readSession();
        if (next.isEmpty()) {
            if (session != null) {
                clear();
            }
            return;
        }
        ReviewSession read = next.get();
        if (session != null && read.id().equals(session.id())) {
            return;
        }
        if (read.done() || read.quests().isEmpty() || read.id().equals(finishedId)) {
            return;
        }
        begin(read);
    }

    private static void begin(ReviewSession read) {
        Optional<JsonObject> saved = ReviewFiles.readState()
                .filter(state ->
                        state.has("id") && read.id().equals(state.get("id").getAsString()));
        String savedStatus = saved.filter(state -> state.has("state"))
                .map(state -> state.get("state").getAsString())
                .orElse("");
        if ("done".equals(savedStatus) || "stopped".equals(savedStatus)) {
            finishedId = read.id();
            return;
        }
        int start = saved.filter(state -> state.has("index"))
                .map(state -> state.get("index").getAsInt())
                .orElse(0);
        session = read;
        timeline = new ReviewTimeline(read.quests().size(), read.delay(), start);
        needsOpen = true;
        listOpen = false;
        confirmStop = false;
        editingDelay = false;
        listScroll = 0;
        published = "";
        lastNanos = 0L;
        keepListOnCurrent();
        toast(
                Component.translatable("questaddons.review.started"),
                Component.translatable(
                        "questaddons.review.started_detail", read.quests().size()));
    }

    private static void finish(String status) {
        if (session == null || timeline == null) {
            return;
        }
        write(status, timeline.index());
        finishedId = session.id();
        if (session.local()) {
            ReviewFiles.deleteSession();
        }
        int shown = timeline.index() + 1;
        session = null;
        timeline = null;
        confirmStop = false;
        listOpen = false;
        needsOpen = false;
        if ("done".equals(status)) {
            toast(
                    Component.translatable("questaddons.review.finished"),
                    Component.translatable("questaddons.review.finished_detail", shown));
        } else {
            toast(Component.translatable("questaddons.review.stopped"), null);
        }
    }

    private static void clear() {
        if (session != null) {
            finishedId = session.id();
        }
        session = null;
        timeline = null;
        confirmStop = false;
        listOpen = false;
        needsOpen = false;
    }

    private static void publish(boolean open) {
        if (!active()) {
            return;
        }
        String status = timeline.paused() ? "paused" : open ? "running" : "book_closed";
        String key = session.id() + "|" + timeline.index() + "|" + status + "|" + timeline.delaySeconds();
        if (!key.equals(published)) {
            published = key;
            write(status, timeline.index());
        }
    }

    private static void write(String status, int index) {
        JsonObject state = new JsonObject();
        state.addProperty("id", session.id());
        state.addProperty("controller", NAME);
        state.addProperty("index", index);
        state.addProperty("state", status);
        state.addProperty("quest", session.quests().get(index).quest());
        state.addProperty("delay", timeline.delaySeconds());
        ReviewFiles.writeState(state);
    }

    private static void toast(Component title, @Nullable Component detail) {
        SystemToast.addOrUpdate(
                Minecraft.getInstance().getToastManager(),
                SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                title,
                detail);
    }
}
