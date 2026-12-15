package net.vansencool.velocyx.api.spot;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Opt in stricter spot checks assembled from built in rules and custom predicates.
 */
@SuppressWarnings({"unused", "UnusedReturnValue"})
public final class AdvancedRules {
    private final List<AdvancedRule> rules = new ArrayList<>();

    private AdvancedRules() {
    }

    /**
     * Fresh advanced rule assembler with no checks.
     */
    public static @NotNull AdvancedRules create() {
        return new AdvancedRules();
    }

    /**
     * Requires solid blocks directly beneath the floor to the given depth.
     */
    public @NotNull AdvancedRules floorSolidDepth(int depth) {
        return rule(new AdvancedRule.FloorSolidDepth(depth));
    }

    /**
     * Requires solid blocks beneath each of the eight neighbor columns to the given depth.
     */
    public @NotNull AdvancedRules neighborSolidDepth(int depth) {
        return rule(new AdvancedRule.NeighborSolidDepth(depth));
    }

    /**
     * Requires every column within the radius to have a floor within the tolerance.
     */
    public @NotNull AdvancedRules flatArea(int radius, int tolerance) {
        return rule(new AdvancedRule.FlatArea(radius, tolerance));
    }

    /**
     * Requires no liquid at floor level and air above for every column within the radius.
     */
    public @NotNull AdvancedRules openArea(int radius, int height) {
        return rule(new AdvancedRule.OpenArea(radius, height));
    }

    /**
     * Rejects spots with any liquid within the radius at floor and headroom level.
     */
    public @NotNull AdvancedRules liquidClearance(int radius) {
        return rule(new AdvancedRule.LiquidClearance(radius));
    }

    /**
     * Rejects spots with the material anywhere in the cube of the radius around the floor.
     */
    public @NotNull AdvancedRules bannedNear(@NotNull Material material, int radius) {
        return rule(new AdvancedRule.BannedNear(material, radius));
    }

    /**
     * Adds a custom check.
     */
    public @NotNull AdvancedRules check(@NotNull SpotCheck custom) {
        return rule(new AdvancedRule.Custom(custom));
    }

    /**
     * All assembled rules in insertion order.
     */
    public @NotNull List<AdvancedRule> rules() {
        return List.copyOf(rules);
    }

    private @NotNull AdvancedRules rule(@NotNull AdvancedRule rule) {
        rules.add(rule);
        return this;
    }
}
