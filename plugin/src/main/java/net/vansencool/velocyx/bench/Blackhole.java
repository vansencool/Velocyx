package net.vansencool.velocyx.bench;

import net.vansencool.velocyx.rtp.result.SearchResult;
import org.jetbrains.annotations.NotNull;

/**
 * Sink mixing each search into a running state the caller must read so the JIT cannot drop the work.
 */
public final class Blackhole {
    private long state = 0x9E3779B97F4A7C15L;

    /**
     * Mixes a search result into the state.
     */
    public void consume(@NotNull SearchResult result) {
        long value = result.scanned();
        if (result.spot() != null) {
            value = value * 31 + result.spot().x();
            value = value * 31 + result.spot().y();
            value = value * 31 + result.spot().z();
        }
        this.state = (state ^ value) * 0x100000001B3L;
    }

    /**
     * Final mixed state, read so the consumed results stay live.
     */
    public long state() {
        return state;
    }
}
