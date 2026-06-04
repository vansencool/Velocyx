package net.vansencool.velocyx.bench.result;

/**
 * Aggregate counts from a timed benchmark run.
 */
public record BenchResult(long searches, long hits, long chunks, long nanos) {

    /**
     * Completed searches per second.
     */
    public double searchesPerSecond() {
        return searches * 1_000_000_000.0 / nanos;
    }

    /**
     * Chunks decoded per second.
     */
    public double chunksPerSecond() {
        return chunks * 1_000_000_000.0 / nanos;
    }

    /**
     * Mean milliseconds per search.
     */
    public double millisPerSearch() {
        return nanos / 1_000_000.0 / searches;
    }

    /**
     * Mean chunks decoded per search.
     */
    public double chunksPerSearch() {
        return (double) chunks / searches;
    }

    /**
     * Fraction of searches that found a spot.
     */
    public double hitRate() {
        return (double) hits / searches;
    }
}
