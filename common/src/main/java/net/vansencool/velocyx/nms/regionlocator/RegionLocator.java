package net.vansencool.velocyx.nms.regionlocator;

import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/**
 * Locator of the folder holding the region files of a world.
 */
public interface RegionLocator {

    /**
     * Folder holding the region files of the world.
     */
    @NotNull Path regionDir(@NotNull World world);
}
