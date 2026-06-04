package net.vansencool.velocyx.region.safespot.finder;

import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.region.nbt.FastChunkBlocks;
import net.vansencool.velocyx.region.safespot.SafeSpot;
import net.vansencool.velocyx.region.safespot.SpotCheck;
import net.vansencool.velocyx.region.safespot.SpotContext;
import net.vansencool.velocyx.region.safespot.rules.SafeSpotRules;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Validates standing spots in a decoded chunk against fluent safe spot rules.
 */
public final class SafeSpotFinder {
    private final int minY;
    private final int maxY;
    private final SafeSpotRules rules;

    public SafeSpotFinder(int minY, int maxY, @NotNull SafeSpotRules rules) {
        this.minY = Math.max(minY, rules.minY());
        this.maxY = Math.min(maxY, rules.maxY());
        this.rules = rules;
    }

    private static boolean passesAdvanced(@NotNull SpotContext context, @NotNull List<SpotCheck> advanced) {
        for (SpotCheck check : advanced) {
            if (!check.accepts(context)) {
                return false;
            }
        }
        return true;
    }

    /**
     * First safe spot found scanning columns of the chunk, or null when none exist.
     */
    public @Nullable SafeSpot find(@NotNull FastChunkBlocks blocks, int chunkX, int chunkZ) {
        SpotContext context = new SpotContext(blocks, chunkX, chunkZ);
        List<SpotCheck> advanced = rules.advanced() == null ? List.of() : rules.advanced().checks();
        int step = rules.sampleStep();
        for (int localX = 0; localX < 16; localX += step) {
            for (int localZ = 0; localZ < 16; localZ += step) {
                int floorY = topFloor(blocks, localX, localZ);
                if (floorY == Integer.MIN_VALUE || !hasHeadroom(blocks, localX, floorY, localZ)) {
                    continue;
                }
                context.at(localX, floorY, localZ);
                if (passesAdvanced(context, advanced)) {
                    return new SafeSpot((chunkX << 4) + localX, floorY + 1, (chunkZ << 4) + localZ);
                }
            }
        }
        return null;
    }

    private int topFloor(@NotNull FastChunkBlocks blocks, int localX, int localZ) {
        int surface = blocks.surfaceY(localX, localZ);
        int top = surface == Integer.MIN_VALUE ? Math.min(maxY, blocks.highestY()) : Math.min(maxY, surface);
        for (int y = top; y >= minY; y--) {
            BlockState state = blocks.block(localX, y, localZ);
            if (state == null || state.isAir()) {
                continue;
            }
            return isStandable(state) ? y : Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }

    private boolean isStandable(@NotNull BlockState state) {
        if (!state.blocksMotion() || state.liquid() || rules.banned().contains(state.getBlock())) {
            return false;
        }
        return rules.requiredBelow().isEmpty() || rules.requiredBelow().contains(state.getBlock());
    }

    private boolean hasHeadroom(@NotNull FastChunkBlocks blocks, int localX, int floorY, int localZ) {
        for (int i = 1; i <= rules.headroom(); i++) {
            BlockState above = blocks.block(localX, floorY + i, localZ);
            if (above != null && !above.isAir()) {
                return false;
            }
        }
        return true;
    }
}
