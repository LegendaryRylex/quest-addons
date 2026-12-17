package dev.rylex.questaddons.client.theme;

import java.util.List;
import java.util.stream.IntStream;

public record AnimationFrames(int[] order) {
    public record Frame(int index, int time) {}

    public static AnimationFrames still() {
        return new AnimationFrames(new int[] {0});
    }

    public static AnimationFrames of(List<Frame> listed, int available, int defaultTime) {
        List<Frame> frames = listed.stream()
                .filter(frame -> frame.index() >= 0 && frame.index() < available)
                .toList();
        if (frames.isEmpty()) {
            frames = IntStream.range(0, available)
                    .mapToObj(index -> new Frame(index, defaultTime))
                    .toList();
        }
        int[] order = frames.stream()
                .flatMapToInt(frame -> IntStream.generate(frame::index).limit(Math.max(1, frame.time())))
                .toArray();
        return order.length == 0 ? still() : new AnimationFrames(order);
    }

    public int duration() {
        return order.length;
    }

    public int at(int tick) {
        return order[Math.floorMod(tick, order.length)];
    }
}
