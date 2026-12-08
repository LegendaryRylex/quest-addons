package dev.rylex.questaddons.throughput;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ThroughputTelemetry {
    private static final long EXPIRE_NANOS = 3_000_000_000L;
    private static final Map<Key, Entry> CACHE = new ConcurrentHashMap<>();

    private ThroughputTelemetry() {}

    static void update(UUID teamId, long taskId, long currentRate) {
        CACHE.put(new Key(teamId, taskId), new Entry(currentRate, System.nanoTime()));
    }

    public static Optional<Entry> get(UUID teamId, long taskId) {
        Key key = new Key(teamId, taskId);
        Entry entry = CACHE.get(key);
        if (entry == null) {
            return Optional.empty();
        }
        if (System.nanoTime() - entry.receivedNanos() > EXPIRE_NANOS) {
            CACHE.remove(key, entry);
            return Optional.empty();
        }
        return Optional.of(entry);
    }

    private record Key(UUID teamId, long taskId) {}

    public record Entry(long currentRate, long receivedNanos) {}
}
