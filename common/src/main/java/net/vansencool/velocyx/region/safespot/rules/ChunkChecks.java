package net.vansencool.velocyx.region.safespot.rules;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.api.spot.AdvancedRule;
import net.vansencool.velocyx.nms.motion.MotionCheck;
import net.vansencool.velocyx.region.safespot.ChunkSpotContext;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Compiler of advanced rules into checks over raw block states.
 */
public final class ChunkChecks {

    private ChunkChecks() {
    }

    /**
     * Checks equivalent to the rules, in the same order.
     */
    public static @NotNull List<ChunkCheck> compile(@NotNull List<AdvancedRule> rules, @NotNull MotionCheck motion) {
        List<ChunkCheck> checks = new ArrayList<>(rules.size());
        for (AdvancedRule rule : rules) {
            checks.add(compile(rule, motion));
        }
        return checks;
    }

    private static @NotNull ChunkCheck compile(@NotNull AdvancedRule rule, @NotNull MotionCheck motion) {
        return switch (rule) {
            case AdvancedRule.FloorSolidDepth floor -> context -> solidColumn(context, motion, 0, 0, floor.depth());
            case AdvancedRule.NeighborSolidDepth neighbor -> neighborSolidDepth(motion, neighbor.depth());
            case AdvancedRule.FlatArea flat -> flatArea(flat.radius(), flat.tolerance());
            case AdvancedRule.OpenArea open -> openArea(open.radius(), open.height());
            case AdvancedRule.LiquidClearance clearance -> liquidClearance(clearance.radius());
            case AdvancedRule.BannedNear banned ->
                    bannedNear(CraftMagicNumbers.getBlock(banned.material()), banned.radius());
            case AdvancedRule.Custom custom -> context -> custom.check().accepts(context);
        };
    }

    private static boolean solidColumn(@NotNull ChunkSpotContext context, @NotNull MotionCheck motion, int dx, int dz, int depth) {
        for (int i = 0; i < depth; i++) {
            BlockState state = context.relativeState(dx, -i, dz);
            if (state == null || state.isAir() || !motion.blocksMotion(state)) {
                return false;
            }
        }
        return true;
    }

    private static @NotNull ChunkCheck neighborSolidDepth(@NotNull MotionCheck motion, int depth) {
        return context -> {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dz != 0) && !solidColumn(context, motion, dx, dz, depth)) {
                        return false;
                    }
                }
            }
            return true;
        };
    }

    private static @NotNull ChunkCheck flatArea(int radius, int tolerance) {
        return context -> {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if ((dx != 0 || dz != 0) && !context.neighborLevel(dx, dz, tolerance)) {
                        return false;
                    }
                }
            }
            return true;
        };
    }

    private static @NotNull ChunkCheck openArea(int radius, int height) {
        return context -> {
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
        };
    }

    private static @NotNull ChunkCheck liquidClearance(int radius) {
        return context -> {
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
        };
    }

    private static @NotNull ChunkCheck bannedNear(@NotNull Block block, int radius) {
        return context -> {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        BlockState state = context.relativeState(dx, dy, dz);
                        if (state != null && state.getBlock() == block) {
                            return false;
                        }
                    }
                }
            }
            return true;
        };
    }
}
