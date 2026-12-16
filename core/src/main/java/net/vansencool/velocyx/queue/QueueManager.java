package net.vansencool.velocyx.queue;

import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.config.VelocyxConfig;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Per world spot queues built when the queue is enabled.
 */
public final class QueueManager {
    private final Map<String, SpotQueue> queues = new HashMap<>();

    public QueueManager(@NotNull Map<String, RTP> endpoints) {
        if (!VelocyxConfig.QUEUE.ENABLED) {
            return;
        }
        for (Map.Entry<String, RTP> entry : endpoints.entrySet()) {
            SpotQueue queue = new SpotQueue(entry.getValue());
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

    /**
     * Stops every queue from refilling.
     */
    public void close() {
        queues.values().forEach(SpotQueue::close);
    }
}
