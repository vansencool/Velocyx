package net.vansencool.velocyx.rtp.result;

import net.vansencool.velocyx.region.safespot.SafeSpot;
import org.jetbrains.annotations.Nullable;

/**
 * Outcome of a scan holding the spot when found and the chunks decoded.
 */
public record SearchResult(@Nullable SafeSpot spot, int scanned) {
}
