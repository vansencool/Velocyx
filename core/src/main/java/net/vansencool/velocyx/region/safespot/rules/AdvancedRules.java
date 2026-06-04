package net.vansencool.velocyx.region.safespot.rules;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.region.safespot.SpotCheck;
import net.vansencool.velocyx.region.safespot.SpotContext;
import org.bukkit.Material;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Opt in stricter spot checks assembled from built in rules and custom predicates.
 */
@SuppressWarnings({"unused", "deprecation"})
public final class AdvancedRules {
    private final List<SpotCheck> checks = new ArrayList<>();

    private AdvancedRules() {
    }

    /**
     * Fresh advanced rule assembler with no checks.
     */
    public static @NotNull AdvancedRules create() {
        return new AdvancedRules();
    }

    private static boolean solidColumn(@NotNull SpotContext context, int dx, int dz, int depth) {
        for (int i = 0; i < depth; i++) {
            BlockState state = context.relativeState(dx, -i, dz);
            if (state == null || state.isAir() || !state.blocksMotion()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Requires solid blocks directly beneath the floor to the given depth.
     */
    public @NotNull AdvancedRules floorSolidDepth(int depth) {
        return check(context -> solidColumn(context, 0, 0, depth));
    }

    /**
     * Requires every column within the radius to have a floor within the tolerance so the ground does not drop off.
     */
    public @NotNull AdvancedRules flatArea(int radius, int tolerance) {
        return check(context -> {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if ((dx != 0 || dz != 0) && !context.neighborLevel(dx, dz, tolerance)) {
                        return false;
                    }
                }
            }
            return true;
        });
    }

    /**
     * Requires solid blocks beneath each of the eight neighbor columns to the given depth.
     */
    public @NotNull AdvancedRules neighborSolidDepth(int depth) {
        return check(context -> {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dz != 0) && !solidColumn(context, dx, dz, depth)) {
                        return false;
                    }
                }
            }
            return true;
        });
    }

    /**
     * Requires no liquid at floor level and air above for every column within the horizontal radius.
     */
    public @NotNull AdvancedRules openArea(int radius, int height) {
        return check(context -> {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    BlockState floor = context.relativeState(dx, 0, dz);
                    if (floor == null || floor.liquid()) {
                        return false;
                    }
                    for (int dy = 1; dy <= height; dy++) {
                        BlockState above = context.relativeState(dx, dy, dz);
                        if (above == null || !above.isAir()) {
                            return false;
                        }
                    }
                }
            }
            return true;
        });
    }

    /**
     * Rejects spots with any liquid within the horizontal radius at floor and headroom level.
     */
    public @NotNull AdvancedRules liquidClearance(int radius) {
        return check(context -> {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockState floor = context.relativeState(dx, 0, dz);
                    BlockState air = context.relativeState(dx, 1, dz);
                    if ((floor != null && floor.liquid()) || (air != null && air.liquid())) {
                        return false;
                    }
                }
            }
            return true;
        });
    }

    /**
     * Rejects spots with the material anywhere in the cube of the given radius around the floor.
     */
    public @NotNull AdvancedRules bannedNear(@NotNull Material material, int radius) {
        Block block = CraftMagicNumbers.getBlock(material);
        return check(context -> {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        BlockState state = context.relativeState(dx, dy, dz);
                        if (state != null && state.is(block)) {
                            return false;
                        }
                    }
                }
            }
            return true;
        });
    }

    /**
     * Adds a custom check.
     */
    public @NotNull AdvancedRules check(@NotNull SpotCheck custom) {
        checks.add(custom);
        return this;
    }

    /**
     * All assembled checks.
     */
    public @NotNull List<SpotCheck> checks() {
        return checks;
    }
}
