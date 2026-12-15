package net.vansencool.velocyx.nms.motion.impl;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.nms.motion.MotionCheck;
import org.jetbrains.annotations.NotNull;

/**
 * Motion check backed by the blocks motion block tag.
 */
public final class V26_3MotionCheck implements MotionCheck {

    @Override
    public boolean blocksMotion(@NotNull BlockState state) {
        return state.is(BlockTags.BLOCKS_MOTION);
    }
}
