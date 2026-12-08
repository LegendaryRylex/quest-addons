package dev.rylex.questaddons.client.review;

public final class ReviewTimeline {
    public static final long MIN_DELAY_MS = 500L;
    public static final long MAX_DELAY_MS = 120_000L;

    private final int size;
    private long delayMs;
    private int index;
    private long remainingMs;
    private boolean paused;
    private boolean ended;

    public ReviewTimeline(int size, double delaySeconds, int start) {
        this.size = size;
        this.delayMs = Math.max(0L, Math.round(delaySeconds * 1000.0));
        this.index = Math.max(0, Math.min(start, Math.max(0, size - 1)));
        this.remainingMs = delayMs;
        this.ended = size <= 0;
    }

    public boolean tick(long elapsedMs, boolean counting) {
        if (ended || paused || !counting) {
            return false;
        }
        remainingMs -= Math.max(0L, elapsedMs);
        return remainingMs <= 0 && advance();
    }

    public boolean next() {
        paused = false;
        return advance();
    }

    public boolean previous() {
        if (ended) {
            return false;
        }
        remainingMs = delayMs;
        if (index == 0) {
            return false;
        }
        index--;
        return true;
    }

    public boolean jump(int target) {
        if (ended || target < 0 || target >= size) {
            return false;
        }
        remainingMs = delayMs;
        boolean moved = target != index;
        index = target;
        return moved;
    }

    public void setDelay(double seconds) {
        long next = Math.max(MIN_DELAY_MS, Math.min(MAX_DELAY_MS, Math.round(seconds * 1000.0)));
        remainingMs = Math.max(Math.min(MIN_DELAY_MS, next), Math.min(next, remainingMs + next - delayMs));
        delayMs = next;
    }

    public double delaySeconds() {
        return delayMs / 1000.0;
    }

    public void pause() {
        paused = !ended;
    }

    public void resume() {
        paused = false;
    }

    public boolean paused() {
        return paused;
    }

    public boolean ended() {
        return ended;
    }

    public int index() {
        return index;
    }

    public int size() {
        return size;
    }

    public long remainingMs() {
        return Math.max(0L, remainingMs);
    }

    public float fraction() {
        return delayMs == 0L ? 0.0F : (float) remainingMs() / (float) delayMs;
    }

    private boolean advance() {
        if (ended) {
            return false;
        }
        if (index + 1 >= size) {
            ended = true;
            return true;
        }
        index++;
        remainingMs = delayMs;
        return true;
    }
}
