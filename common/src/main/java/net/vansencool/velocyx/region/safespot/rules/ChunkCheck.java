package net.vansencool.velocyx.region.safespot.rules;

import net.vansencool.velocyx.region.safespot.ChunkSpotContext;
import org.jetbrains.annotations.NotNull;

/**
 * Predicate over a candidate floor in a decoded chunk.
 */
@FunctionalInterface
public interface ChunkCheck {

    /**
     * True when the spot satisfies the check.
     */
    boolean accepts(@NotNull ChunkSpotContext context);
}
