package net.vansencool.velocyx.region.safespot.blocks;

import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block states of one chunk addressed by in chunk column and world Y.
 */
public interface BlockSource {

    /**
     * Block state at the in chunk position, or null when outside the stored height.
     */
    @Nullable BlockState block(int localX, int worldY, int localZ);
}
