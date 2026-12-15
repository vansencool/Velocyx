package net.vansencool.velocyx.region.safespot.finder;

import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.region.safespot.ChunkSpotContext;
import net.vansencool.velocyx.region.safespot.blocks.BlockSource;
import net.vansencool.velocyx.region.safespot.blocks.impl.FastChunkBlocks;
import net.vansencool.velocyx.region.safespot.rules.ChunkCheck;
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

    private static boolean passesAdvanced(@NotNull ChunkSpotContext context, @NotNull List<ChunkCheck> advanced) {
        for (ChunkCheck check : advanced) {
            if (!check.accepts(context)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isSolid(@Nullable BlockState state) {
        return state != null && !state.isAir();
    }

    /**
     * First safe spot found scanning columns of the chunk, or null when none exist.
     */
    public @Nullable SafeSpot find(@NotNull FastChunkBlocks blocks, int chunkX, int chunkZ) {
        ChunkSpotContext context = new ChunkSpotContext(blocks, chunkX, chunkZ);
        List<ChunkCheck> advanced = rules.checks();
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
        int highest = surface == Integer.MIN_VALUE ? blocks.highestY() : surface;
        int top = Math.min(maxY, highest);
        if (highest > maxY) {
            while (top >= minY && isSolid(blocks.block(localX, top, localZ))) {
                top--;
            }
        }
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
        if (!rules.motionCheck().blocksMotion(state) || state.liquid() || rules.banned().contains(state.getBlock())) {
            return false;
        }
        return rules.requiredBelow().isEmpty() || rules.requiredBelow().contains(state.getBlock());
    }

    /**
     * Whether the floor at the in chunk position still passes every rule in the block source.
     */
    public boolean accepts(@NotNull BlockSource blocks, int chunkX, int chunkZ, int localX, int floorY, int localZ) {
        if (floorY < minY || floorY > maxY) {
            return false;
        }
        BlockState floor = blocks.block(localX, floorY, localZ);
        if (floor == null || !isStandable(floor) || !hasHeadroom(blocks, localX, floorY, localZ)) {
            return false;
        }
        ChunkSpotContext context = new ChunkSpotContext(blocks, chunkX, chunkZ);
        context.at(localX, floorY, localZ);
        return passesAdvanced(context, rules.checks());
    }

    private boolean hasHeadroom(@NotNull BlockSource blocks, int localX, int floorY, int localZ) {
        for (int i = 1; i <= rules.headroom(); i++) {
            BlockState above = blocks.block(localX, floorY + i, localZ);
            if (above != null && !above.isAir()) {
                return false;
            }
        }
        return true;
    }
}
