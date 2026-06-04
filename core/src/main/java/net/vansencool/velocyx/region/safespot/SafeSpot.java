package net.vansencool.velocyx.region.safespot;

import org.jetbrains.annotations.NotNull;

/**
 * Block position of a validated standing spot.
 */
public record SafeSpot(int x, int y, int z) {
    /**
     * Center of the block on the horizontal plane.
     */
    public double centerX() {
        return x + 0.5;
    }

    /**
     * Center of the block on the horizontal plane.
     */
    public double centerZ() {
        return z + 0.5;
    }

    /**
     * String form for messages.
     */
    public @NotNull String describe() {
        return x + " " + y + " " + z;
    }
}
