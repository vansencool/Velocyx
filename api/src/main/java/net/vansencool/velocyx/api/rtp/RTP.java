package net.vansencool.velocyx.api.rtp;

import net.vansencool.velocyx.api.rtp.area.SearchArea;
import net.vansencool.velocyx.api.spot.SafeSpot;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Random teleport endpoint for one world.
 */
public interface RTP {

    /**
     * World this endpoint teleports into.
     */
    @NotNull World world();

    /**
     * Runs one search and returns the spot and scan count.
     */
    @NotNull SearchResult search() throws IOException;

    /**
     * Columns a spot may currently land in, from the radius and the live world border.
     */
    @NotNull SearchArea area();

    /**
     * Whether the spot still passes every rule in the live world, true when its chunk is not loaded.
     */
    boolean verify(@NotNull SafeSpot spot);

    /**
     * Stops accepting searches while letting running ones finish.
     */
    void close();
}
