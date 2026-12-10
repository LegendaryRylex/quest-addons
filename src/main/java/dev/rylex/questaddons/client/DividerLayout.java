package dev.rylex.questaddons.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class DividerLayout {
    public static final int LINE_HEIGHT = 9;
    public static final int DEFAULT_SPACING = 2;
    public static final int MAX_SPACING = 16;
    public static final int MAX_SCALE = 4;
    public static final int DEFAULT_WIDTH = 0;
    public static final int MAX_WIDTH = 4096;
    public static final int MAX_SECTIONS = 32;

    private DividerLayout() {}

    public enum Align {
        LEFT,
        CENTER,
        RIGHT;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Optional<Align> byId(String id) {
            for (Align align : values()) {
                if (align.id().equals(id)) {
                    return Optional.of(align);
                }
            }
            return Optional.empty();
        }
    }

    public record Segment(int x, int width, boolean fromEnd) {}

    public record Tile(int x, int width, int offset) {}

    public record Placement(Segment middle, List<Segment> ruler) {}

    public static int height(int spacing, int partHeight) {
        return Math.max(Math.max(1, spacing) * LINE_HEIGHT - 1, partHeight);
    }

    public static int clampSpacing(int spacing) {
        return Math.max(1, Math.min(MAX_SPACING, spacing));
    }

    public static int clampScale(int scale) {
        return Math.max(1, Math.min(MAX_SCALE, scale));
    }

    public static int clampSections(int sections) {
        return Math.max(0, Math.min(MAX_SECTIONS, sections));
    }

    public static int[] sectionCounts(List<Segment> segments, int sections) {
        int[] counts = new int[segments.size()];
        int total = segments.stream().mapToInt(Segment::width).sum();
        if (sections <= 0 || total <= 0) {
            return counts;
        }
        int given = 0;
        for (int i = 0; i < counts.length; i++) {
            counts[i] = sections * segments.get(i).width() / total;
            given += counts[i];
        }
        while (given < sections) {
            int best = 0;
            long bestRest = -1;
            for (int i = 0; i < counts.length; i++) {
                long rest = (long) sections * segments.get(i).width() - (long) counts[i] * total;
                if (rest > bestRest) {
                    bestRest = rest;
                    best = i;
                }
            }
            counts[best]++;
            given++;
        }
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] == 0 && segments.get(i).width() > 0) {
                counts[i] = 1;
            }
        }
        return counts;
    }

    public static List<Segment> slices(Segment segment, int count) {
        List<Segment> slices = new ArrayList<>();
        if (count <= 0 || segment.width() <= 0) {
            return slices;
        }
        for (int i = 0; i < count; i++) {
            int left = segment.x() + segment.width() * i / count;
            int right = segment.x() + segment.width() * (i + 1) / count;
            if (right > left) {
                slices.add(new Segment(left, right - left, false));
            }
        }
        return slices;
    }

    public static int clampWidth(int width) {
        return Math.max(DEFAULT_WIDTH, Math.min(MAX_WIDTH, width));
    }

    public static int span(int room, int width) {
        return width <= DEFAULT_WIDTH ? room - 2 : width;
    }

    public static Placement place(int available, Align align, int width, int middleWidth) {
        int room = Math.max(0, available);
        int middle = Math.min(Math.max(0, middleWidth), room);
        int span = Math.min(room, Math.max(middle, span(room, width)));
        int start =
                switch (align) {
                    case LEFT -> 0;
                    case CENTER -> (room - span) / 2;
                    case RIGHT -> room - span;
                };
        int middleX =
                switch (align) {
                    case LEFT -> start;
                    case CENTER -> start + (span - middle) / 2;
                    case RIGHT -> start + span - middle;
                };
        List<Segment> ruler = new ArrayList<>();
        if (middleX > start) {
            ruler.add(new Segment(start, middleX - start, true));
        }
        int end = start + span;
        if (end > middleX + middle) {
            ruler.add(new Segment(middleX + middle, end - middleX - middle, false));
        }
        return new Placement(new Segment(middleX, middle, false), List.copyOf(ruler));
    }

    public static List<Tile> tiles(Segment segment, int tileWidth) {
        List<Tile> tiles = new ArrayList<>();
        if (tileWidth <= 0 || segment.width() <= 0) {
            return tiles;
        }
        int end = segment.x() + segment.width();
        if (segment.fromEnd()) {
            for (int right = end; right > segment.x(); right -= tileWidth) {
                int left = Math.max(segment.x(), right - tileWidth);
                tiles.add(new Tile(left, right - left, tileWidth - (right - left)));
            }
        } else {
            for (int left = segment.x(); left < end; left += tileWidth) {
                tiles.add(new Tile(left, Math.min(tileWidth, end - left), 0));
            }
        }
        return tiles;
    }
}
