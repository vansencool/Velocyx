package net.vansencool.velocyx.nms.motion.impl;

import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.nms.motion.MotionCheck;
import org.jetbrains.annotations.NotNull;

/**
 * Motion check backed by the block state method.
 */
public final class V1_21MotionCheck implements MotionCheck {

    @Override
    @SuppressWarnings("deprecation")
    public boolean blocksMotion(@NotNull BlockState state) {
        return state.blocksMotion();
    }
}
