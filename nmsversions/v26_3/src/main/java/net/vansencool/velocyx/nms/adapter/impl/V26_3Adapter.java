package net.vansencool.velocyx.nms.adapter.impl;

import net.vansencool.velocyx.nms.motion.impl.V26_3MotionCheck;
import net.vansencool.velocyx.nms.regionlocator.impl.V26_1RegionLocator;

/**
 * Adapter for Minecraft 26.3 and newer.
 */
@SuppressWarnings("unused")
public final class V26_3Adapter extends AbstractAdapter {

    /**
     * Creates the adapter with its version specific parts.
     */
    public V26_3Adapter() {
        super(new V26_1RegionLocator(), new V26_3MotionCheck());
    }
}
