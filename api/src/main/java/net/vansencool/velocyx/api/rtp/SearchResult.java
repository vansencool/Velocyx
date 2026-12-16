package net.vansencool.velocyx.api.rtp;

import net.vansencool.velocyx.api.spot.SafeSpot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Outcome of a scan with the spot when found, the chunks decoded, and how many of them held no usable terrain.
 */
public record SearchResult(@Nullable SafeSpot spot, int scanned, int rejected) {
    public static final @NotNull SearchResult EMPTY = new SearchResult(null, 0, 0);
}
