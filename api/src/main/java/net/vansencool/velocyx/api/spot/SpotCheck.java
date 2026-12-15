package net.vansencool.velocyx.api.spot;

import org.jetbrains.annotations.NotNull;

/**
 * Custom predicate deciding whether a candidate floor passes.
 */
@FunctionalInterface
public interface SpotCheck {

    /**
     * True when the spot satisfies the check.
     */
    boolean accepts(@NotNull SpotContext context);
}
