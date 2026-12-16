package net.vansencool.velocyx.queue;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.config.VelocyxConfig;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Per world pool of validated spots refilled in the background.
 */
public final class SpotQueue {
    private final RTP endpoint;
    private final Queue<SafeSpot> spots = new ConcurrentLinkedQueue<>();
    private final AtomicInteger handedOut = new AtomicInteger();
    private final AtomicBoolean refilling = new AtomicBoolean();
    private volatile boolean closed;

    public SpotQueue(@NotNull RTP endpoint) {
        this.endpoint = endpoint;
    }

    /**
     * Next ready spot, or null when the pool is empty.
     */
    public @Nullable SafeSpot poll() {
        SafeSpot spot = spots.poll();
        if (spot != null && due(handedOut.incrementAndGet())) {
            requestRefill();
        }
        return spot;
    }

    /**
     * Fills the pool toward its size when it is short.
     */
    public void requestRefill() {
        if (closed || spots.size() >= VelocyxConfig.QUEUE.SIZE || !refilling.compareAndSet(false, true)) {
            return;
        }
        Bukkit.getAsyncScheduler().runNow(Velocyx.instance(), scheduled -> fill());
    }

    /**
     * Stops refilling the pool.
     */
    public void close() {
        this.closed = true;
    }

    private boolean due(int count) {
        return switch (VelocyxConfig.QUEUE.REFILL.MODE) {
            case THRESHOLD -> spots.size() <= VelocyxConfig.QUEUE.REFILL.AT_OR_BELOW;
            case EVERY -> count % VelocyxConfig.QUEUE.REFILL.AFTER_TELEPORTS == 0;
        };
    }

    private void fill() {
        try {
            int misses = 0;
            while (!closed && spots.size() < VelocyxConfig.QUEUE.SIZE && misses < VelocyxConfig.QUEUE.SIZE * 4) {
                SafeSpot spot = endpoint.search().spot();
                if (spot == null) {
                    break;
                }
                if (spots.contains(spot)) {
                    misses++;
                    continue;
                }
                spots.add(spot);
            }
        } catch (Exception failure) {
            if (!closed) {
                Velocyx.LOGGER.error("queue refill failed", failure);
            }
        } finally {
            refilling.set(false);
        }
    }
}
