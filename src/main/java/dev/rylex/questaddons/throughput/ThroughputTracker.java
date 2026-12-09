package dev.rylex.questaddons.throughput;

import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = dev.rylex.questaddons.QuestAddons.MOD_ID)
public final class ThroughputTracker {
    private static final int EVALUATE_INTERVAL = 20;
    private static final int SYNC_INTERVAL = 10;
    private static final int IDLE_TIMEOUT = 1200;
    private static final Map<Key, Entry> ENTRIES = new HashMap<>();

    private ThroughputTracker() {}

    static void record(UUID teamId, ThroughputTask task, long amount) {
        ServerQuestFile file = ServerQuestFile.getInstance();
        if (amount <= 0L || file == null) {
            return;
        }
        long tick = now(file.server);
        Entry entry = ENTRIES.computeIfAbsent(new Key(teamId, task.id), k -> new Entry(tick));
        entry.samples.addTo(tick, amount);
        entry.windowSum += amount;
        entry.lastActivityTick = tick;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerQuestFile file = ServerQuestFile.getInstance();
        if (ENTRIES.isEmpty() || file == null) {
            return;
        }
        long tick = now(event.getServer());
        Iterator<Map.Entry<Key, Entry>> iterator = ENTRIES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Key, Entry> mapEntry = iterator.next();
            Key key = mapEntry.getKey();
            Entry entry = mapEntry.getValue();
            TeamData data = file.getNullableTeamData(key.teamId());
            if (data == null
                    || !(file.getTask(key.taskId()) instanceof ThroughputTask task)
                    || data.isCompleted(task)) {
                iterator.remove();
                continue;
            }
            prune(entry, tick, task.getWindow());
            entry.currentRate = entry.windowSum * 20L / task.getWindow();
            if (tick - entry.lastEvalTick >= EVALUATE_INTERVAL) {
                evaluate(data, task, entry, tick);
            }
            if (tick - entry.lastSyncTick >= SYNC_INTERVAL) {
                entry.lastSyncTick = tick;
                ThroughputSync payload = new ThroughputSync(key.teamId(), key.taskId(), entry.currentRate);
                for (ServerPlayer member : data.getOnlineMembers()) {
                    PacketDistributor.sendToPlayer(member, payload);
                }
            }
            boolean idle = entry.windowSum <= 0L && tick - entry.lastActivityTick > IDLE_TIMEOUT;
            boolean settled = entry.windowSum <= 0L && data.getProgress(task) <= 0L;
            if (idle || settled) {
                iterator.remove();
            }
        }
    }

    private static void evaluate(TeamData data, ThroughputTask task, Entry entry, long tick) {
        long elapsed = tick - entry.lastEvalTick;
        entry.lastEvalTick = tick;
        if (!task.isActive(data)) {
            return;
        }
        if (entry.currentRate >= task.getRequiredRate()) {
            entry.belowRateTicks = 0;
            data.setProgress(task, data.getProgress(task) + elapsed);
            return;
        }
        entry.belowRateTicks += (int) elapsed;
        if (entry.belowRateTicks <= task.getGraceTicks()) {
            return;
        }
        if (task.getFailureMode() == ThroughputTask.FailureMode.REGRESS) {
            data.setProgress(task, Math.max(0L, data.getProgress(task) - task.getRegressionRate()));
        } else {
            data.setProgress(task, 0L);
        }
    }

    private static void prune(Entry entry, long tick, int window) {
        var it = entry.samples.long2LongEntrySet().iterator();
        while (it.hasNext()) {
            var sample = it.next();
            if (tick - sample.getLongKey() < window) {
                break;
            }
            entry.windowSum -= sample.getLongValue();
            it.remove();
        }
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private record Key(UUID teamId, long taskId) {}

    private static final class Entry {
        final Long2LongLinkedOpenHashMap samples = new Long2LongLinkedOpenHashMap();
        long windowSum;
        long currentRate;
        int belowRateTicks;
        long lastActivityTick;
        long lastEvalTick;
        long lastSyncTick;

        Entry(long tick) {
            lastActivityTick = tick;
            lastEvalTick = tick;
            lastSyncTick = tick;
        }
    }
}
