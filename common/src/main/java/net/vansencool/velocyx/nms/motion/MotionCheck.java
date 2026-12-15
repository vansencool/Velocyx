package net.vansencool.velocyx.nms.motion;

import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Test of whether a block state stops entity movement.
 */
@SuppressWarnings("BooleanMethodIsAlwaysInverted")
public interface MotionCheck {

    /**
     * Whether the state blocks motion.
     */
    boolean blocksMotion(@NotNull BlockState state);
}
