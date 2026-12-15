package net.vansencool.velocyx.nms.adapter.impl;

import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.rtp.RtpBuilder;
import net.vansencool.velocyx.nms.adapter.NmsAdapter;
import net.vansencool.velocyx.nms.motion.MotionCheck;
import net.vansencool.velocyx.nms.regionlocator.RegionLocator;
import net.vansencool.velocyx.rtp.RtpEndpoint;
import org.jetbrains.annotations.NotNull;

/**
 * Adapter that wires the shared server code to the version specific parts it is given.
 */
public abstract class AbstractAdapter implements NmsAdapter {
    private final RegionLocator regionLocator;
    private final MotionCheck motionCheck;

    /**
     * Creates the adapter with the given version specific parts.
     */
    protected AbstractAdapter(@NotNull RegionLocator regionLocator, @NotNull MotionCheck motionCheck) {
        this.regionLocator = regionLocator;
        this.motionCheck = motionCheck;
    }

    @Override
    public final @NotNull RTP create(@NotNull RtpBuilder builder) {
        return new RtpEndpoint(builder, regionLocator.regionDir(builder.world()), motionCheck);
    }
}
