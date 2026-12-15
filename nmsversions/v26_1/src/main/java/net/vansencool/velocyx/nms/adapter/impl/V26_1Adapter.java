package net.vansencool.velocyx.nms.adapter.impl;

import net.vansencool.velocyx.nms.motion.impl.V1_21MotionCheck;
import net.vansencool.velocyx.nms.regionlocator.impl.V26_1RegionLocator;

/**
 * Adapter for Minecraft 26.1 up to 26.2.
 */
@SuppressWarnings("unused")
public final class V26_1Adapter extends AbstractAdapter {

    /**
     * Creates the adapter with its version specific parts.
     */
    public V26_1Adapter() {
        super(new V26_1RegionLocator(), new V1_21MotionCheck());
    }
}
