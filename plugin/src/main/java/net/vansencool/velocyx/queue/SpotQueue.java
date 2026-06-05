package net.vansencool.velocyx.queue;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.region.safespot.SafeSpot;
import net.vansencool.velocyx.rtp.RTP;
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
    private final QueueSettings settings;
    private final Queue<SafeSpot> spots = new ConcurrentLinkedQueue<>();
    private final AtomicInteger handedOut = new AtomicInteger();
    private final AtomicBoolean refilling = new AtomicBoolean();

    public SpotQueue(@NotNull RTP endpoint, @NotNull QueueSettings settings) {
        this.endpoint = endpoint;
        this.settings = settings;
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
        if (spots.size() >= settings.size() || !refilling.compareAndSet(false, true)) {
            return;
        }
        Velocyx velocyx = Velocyx.instance();
        velocyx.getServer().getScheduler().runTaskAsynchronously(velocyx, this::fill);
    }

    private boolean due(int count) {
        return switch (settings.mode()) {
            case THRESHOLD -> spots.size() <= settings.atOrBelow();
            case EVERY -> count % settings.afterTeleports() == 0;
        };
    }

    private void fill() {
        try {
            int misses = 0;
            while (spots.size() < settings.size() && misses < settings.size() * 4) {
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
            Velocyx.LOGGER.error("queue refill failed", failure);
        } finally {
            refilling.set(false);
        }
    }
}
