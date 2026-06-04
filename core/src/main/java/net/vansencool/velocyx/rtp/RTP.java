package net.vansencool.velocyx.rtp;

import net.vansencool.velocyx.region.safespot.rules.SafeSpotRules;
import net.vansencool.velocyx.rtp.builder.RtpBuilder;
import net.vansencool.velocyx.rtp.result.SearchResult;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Random teleport endpoint for one world.
 */
public final class RTP {
    private final World world;
    private final Path regionDir;
    private final int minSectionY;
    private final int maxSectionY;
    private final SafeSpotRules rules;
    private final int threads;
    private final int attempts;
    private final ExecutorService pool;

    public RTP(@NotNull World world, @NotNull SafeSpotRules rules, int threads, int attempts) {
        this.world = world;
        this.regionDir = regionDir(world);
        this.minSectionY = world.getMinHeight() >> 4;
        this.maxSectionY = (world.getMaxHeight() - 1) >> 4;
        this.rules = rules;
        this.threads = threads;
        this.attempts = attempts;
        this.pool = Executors.newFixedThreadPool(threads);
    }

    /**
     * Fresh teleport assembler.
     */
    public static @NotNull RtpBuilder builder() {
        return new RtpBuilder();
    }

    private static @NotNull Path regionDir(@NotNull World world) {
        File base = world.getWorldFolder();
        return switch (world.getEnvironment()) {
            case NETHER -> new File(base, "DIM-1/region").toPath();
            case THE_END -> new File(base, "DIM1/region").toPath();
            default -> new File(base, "region").toPath();
        };
    }

    /**
     * World this endpoint teleports into.
     */
    public @NotNull World world() {
        return world;
    }

    /**
     * Runs one search and returns the spot and scan count.
     */
    public @NotNull SearchResult search() throws IOException {
        return search(false);
    }

    /**
     * Runs one search, randomly or in sequential region order, returning the spot and scan count.
     */
    public @NotNull SearchResult search(boolean ordered) throws IOException {
        return new RtpSearch(regionDir, minSectionY, maxSectionY, rules, pool, threads).search(attempts, ordered);
    }

    /**
     * Shuts the worker pool down.
     */
    public void close() {
        pool.shutdownNow();
    }
}
