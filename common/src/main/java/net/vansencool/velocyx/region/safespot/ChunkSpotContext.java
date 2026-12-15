package net.vansencool.velocyx.region.safespot;

import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.api.spot.SpotContext;
import net.vansencool.velocyx.region.safespot.blocks.BlockSource;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.block.data.CraftBlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Spot context over one chunk with raw block state access.
 */
public final class ChunkSpotContext implements SpotContext {
    private final BlockSource blocks;
    private final int chunkX;
    private final int chunkZ;
    private int localX;
    private int floorY;
    private int localZ;

    public ChunkSpotContext(@NotNull BlockSource blocks, int chunkX, int chunkZ) {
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

    @Override
    public int x() {
        return (chunkX << 4) + localX;
    }

    @Override
    public int y() {
        return floorY;
    }

    @Override
    public int z() {
        return (chunkZ << 4) + localZ;
    }

    @Override
    public @Nullable BlockData relative(int offsetX, int offsetY, int offsetZ) {
        BlockState state = relativeState(offsetX, offsetY, offsetZ);
        return state == null ? null : CraftBlockData.createData(state);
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
