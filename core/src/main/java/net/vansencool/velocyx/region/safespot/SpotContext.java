package net.vansencool.velocyx.region.safespot;

import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.region.nbt.FastChunkBlocks;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Block lookup around a candidate floor for custom spot checks.
 */
public final class SpotContext {
    private final FastChunkBlocks blocks;
    private final int chunkX;
    private final int chunkZ;
    private int localX;
    private int floorY;
    private int localZ;

    public SpotContext(@NotNull FastChunkBlocks blocks, int chunkX, int chunkZ) {
        this.blocks = blocks;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    /**
     * Positions this context at an in chunk floor for reuse across candidates.
     */
    public void at(int localX, int floorY, int localZ) {
        this.localX = localX;
        this.floorY = floorY;
        this.localZ = localZ;
    }

    /**
     * Floor block world X.
     */
    public int x() {
        return (chunkX << 4) + localX;
    }

    /**
     * Floor block Y.
     */
    public int y() {
        return floorY;
    }

    /**
     * Floor block world Z.
     */
    public int z() {
        return (chunkZ << 4) + localZ;
    }

    /**
     * Block data at a world offset from the floor, or null when outside the chunk or section.
     */
    public @Nullable BlockData relative(int offsetX, int offsetY, int offsetZ) {
        BlockState state = relativeState(offsetX, offsetY, offsetZ);
        return state == null ? null : state.createCraftBlockData();
    }

    /**
     * Block state at a world offset from the floor, or null when outside the chunk or section.
     */
    public @Nullable BlockState relativeState(int offsetX, int offsetY, int offsetZ) {
        int nx = localX + offsetX;
        int nz = localZ + offsetZ;
        if (nx < 0 || nx >= 16 || nz < 0 || nz >= 16) {
            return null;
        }
        return blocks.block(nx, floorY + offsetY, nz);
    }

    /**
     * True when the neighbor column has a non liquid floor within tolerance of the spot floor.
     */
    public boolean neighborLevel(int offsetX, int offsetZ, int tolerance) {
        for (int dy = tolerance; dy >= -tolerance; dy--) {
            BlockState state = relativeState(offsetX, dy, offsetZ);
            if (state == null) {
                return false;
            }
            if (!state.isAir()) {
                return !state.liquid();
            }
        }
        return false;
    }
}
