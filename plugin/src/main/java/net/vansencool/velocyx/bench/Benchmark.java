package net.vansencool.velocyx.bench;

import net.vansencool.velocyx.bench.result.BenchResult;
import net.vansencool.velocyx.rtp.RTP;
import net.vansencool.velocyx.rtp.result.SearchResult;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Timed benchmark of one endpoint that warms up and then measures sustained searches.
 */
public final class Benchmark {
    private final RTP endpoint;
    private final boolean ordered;
    private final long warmupNanos;
    private final long runNanos;
    private final Blackhole blackhole = new Blackhole();

    public Benchmark(@NotNull RTP endpoint, boolean ordered, long warmupNanos, long runNanos) {
        this.endpoint = endpoint;
        this.ordered = ordered;
        this.warmupNanos = warmupNanos;
        this.runNanos = runNanos;
    }

    /**
     * Warms up then measures, returning the aggregate counts.
     */
    public @NotNull BenchResult run() throws IOException {
        loopUntil(warmupNanos);
        return loopUntil(runNanos);
    }

    /**
     * Mixed blackhole state, read after running so the searches stay live.
     */
    public long blackholeState() {
        return blackhole.state();
    }

    private @NotNull BenchResult loopUntil(long durationNanos) throws IOException {
        long searches = 0;
        long hits = 0;
        long chunks = 0;
        long start = System.nanoTime();
        long elapsed;
        do {
            SearchResult result = endpoint.search(ordered);
            blackhole.consume(result);
            searches++;
            chunks += result.scanned();
            if (result.spot() != null) {
                hits++;
            }
            elapsed = System.nanoTime() - start;
        } while (elapsed < durationNanos);
        return new BenchResult(searches, hits, chunks, elapsed);
    }
}
