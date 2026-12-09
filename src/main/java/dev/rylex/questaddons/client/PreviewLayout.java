package dev.rylex.questaddons.client;

public final class PreviewLayout {
    public static final int GAP = 6;
    private static final int MIN_PREVIEW = 80;
    private static final int MIN_EDITOR = 120;

    private static boolean shown;

    private PreviewLayout() {}

    public static boolean shown() {
        return shown;
    }

    public static void resetToSetting() {
        shown = QuestAddonsConfig.LIVE_PREVIEW_OPEN.get();
    }

    public static void toggle() {
        shown = !shown;
    }

    public static boolean fits(int area) {
        return area - MIN_EDITOR >= MIN_PREVIEW;
    }

    public static int previewWidth(int preferred, int area) {
        return Math.min(preferred, area - MIN_EDITOR);
    }
}
