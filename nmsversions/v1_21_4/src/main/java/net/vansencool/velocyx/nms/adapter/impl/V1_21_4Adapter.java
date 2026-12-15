package net.vansencool.velocyx.nms.adapter.impl;

import net.vansencool.velocyx.nms.motion.impl.V1_21MotionCheck;
import net.vansencool.velocyx.nms.regionlocator.impl.V1_21_4RegionLocator;

/**
 * Adapter for Minecraft 1.21.4 up to 1.21.11.
 */
@SuppressWarnings("unused")
public final class V1_21_4Adapter extends AbstractAdapter {

    /**
     * Creates the adapter with its version specific parts.
     */
    public V1_21_4Adapter() {
        super(new V1_21_4RegionLocator(), new V1_21MotionCheck());
    }
}
