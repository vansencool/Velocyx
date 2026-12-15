package net.vansencool.velocyx.nms.regionlocator.impl;

import net.minecraft.server.level.ServerLevel;
import net.vansencool.velocyx.nms.regionlocator.RegionLocator;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/**
 * Region locator that asks the storage access held by the level under its older field name.
 */
public final class V1_21RegionLocator implements RegionLocator {

    @Override
    public @NotNull Path regionDir(@NotNull World world) {
        ServerLevel level = ((CraftWorld) world).getHandle();
        return level.convertable.getDimensionPath(level.dimension()).resolve("region");
    }
}
