package dev.rylex.questaddons.client;

public final class SplitBounds {
    private SplitBounds() {}

    public static int clamp(int axis, int position, int minSide, int divider) {
        return Math.max(minSide, Math.min(position, axis - minSide - divider));
    }
}
