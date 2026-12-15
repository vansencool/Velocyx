package net.vansencool.velocyx.api.rtp;

import net.vansencool.velocyx.api.spot.SafeSpot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Outcome of a scan with the spot when found, the chunks decoded, and where the time went.
 */
public record SearchResult(@Nullable SafeSpot spot, int scanned, int rejected, long readNanos, long decodeNanos,
                           long rejectedDecodeNanos) {
    public static final @NotNull SearchResult EMPTY = new SearchResult(null, 0, 0, 0, 0, 0);
}
