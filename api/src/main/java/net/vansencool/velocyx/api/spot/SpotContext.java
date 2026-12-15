package net.vansencool.velocyx.api.spot;

import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.Nullable;

/**
 * Block lookup around a candidate floor for custom spot checks.
 */
@SuppressWarnings("unused")
public interface SpotContext {

    /**
     * Floor block world X.
     */
    int x();

    /**
     * Floor block Y.
     */
    int y();

    /**
     * Floor block world Z.
     */
    int z();

    /**
     * Block data at a world offset from the floor, or null when outside the chunk or section.
     */
    @Nullable BlockData relative(int offsetX, int offsetY, int offsetZ);
}
