package net.vansencool.velocyx.region.safespot.blocks.impl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.vansencool.velocyx.region.safespot.blocks.BlockSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Block source over a loaded chunk, read on the main thread.
 */
public final class LiveChunkBlocks implements BlockSource {
    private final LevelChunk chunk;
    private final int baseX;
    private final int baseZ;
    private final int minY;
    private final int maxY;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public LiveChunkBlocks(@NotNull LevelChunk chunk, int chunkX, int chunkZ, int minY, int maxY) {
        this.chunk = chunk;
        this.baseX = chunkX << 4;
        this.baseZ = chunkZ << 4;
        this.minY = minY;
        this.maxY = maxY;
    }

    @Override
    public @Nullable BlockState block(int localX, int worldY, int localZ) {
        if (worldY < minY || worldY > maxY) {
            return null;
        }
        return chunk.getBlockState(pos.set(baseX + localX, worldY, baseZ + localZ));
    }
}
