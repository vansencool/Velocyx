package net.vansencool.velocyx.api.spot;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * One opt in check applied to a candidate floor.
 */
public sealed interface AdvancedRule {

    /**
     * Solid blocks directly beneath the floor to the given depth.
     */
    record FloorSolidDepth(int depth) implements AdvancedRule {
    }

    /**
     * Solid blocks beneath each of the eight neighbor columns to the given depth.
     */
    record NeighborSolidDepth(int depth) implements AdvancedRule {
    }

    /**
     * Every column within the radius has a floor within the tolerance.
     */
    record FlatArea(int radius, int tolerance) implements AdvancedRule {
    }

    /**
     * No liquid at floor level and air above for every column within the radius.
     */
    record OpenArea(int radius, int height) implements AdvancedRule {
    }

    /**
     * No liquid within the radius at floor and headroom level.
     */
    record LiquidClearance(int radius) implements AdvancedRule {
    }

    /**
     * No block of the material anywhere in the cube of the radius around the floor.
     */
    record BannedNear(@NotNull Material material, int radius) implements AdvancedRule {
    }

    /**
     * Custom predicate over Bukkit block data.
     */
    record Custom(@NotNull SpotCheck check) implements AdvancedRule {
    }
}
