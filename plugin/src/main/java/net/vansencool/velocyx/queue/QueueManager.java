package net.vansencool.velocyx.queue;

import net.vansencool.velocyx.region.safespot.SafeSpot;
import net.vansencool.velocyx.rtp.RTP;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Per world spot queues built when the queue is enabled.
 */
public final class QueueManager {
    private final Map<String, SpotQueue> queues = new HashMap<>();

    public QueueManager(@NotNull Map<String, RTP> endpoints, @NotNull QueueSettings settings) {
        if (!settings.enabled()) {
            return;
        }
        for (Map.Entry<String, RTP> entry : endpoints.entrySet()) {
            SpotQueue queue = new SpotQueue(entry.getValue(), settings);
            queues.put(entry.getKey(), queue);
            queue.requestRefill();
        }
    }

    /**
     * Next ready spot for the world, or null when no queue holds one.
     */
    public @Nullable SafeSpot poll(@NotNull String worldName) {
        SpotQueue queue = queues.get(worldName);
        return queue == null ? null : queue.poll();
    }
}
