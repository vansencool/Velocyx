package net.vansencool.velocyx.rtp;

import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.rtp.RtpBuilder;
import net.vansencool.velocyx.api.rtp.SearchResult;
import net.vansencool.velocyx.api.rtp.area.SearchArea;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.nms.motion.MotionCheck;
import net.vansencool.velocyx.region.safespot.blocks.impl.LiveChunkBlocks;
import net.vansencool.velocyx.region.safespot.finder.SafeSpotFinder;
import net.vansencool.velocyx.region.safespot.rules.SafeSpotRules;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Random teleport endpoint for one world reading its region files directly.
 */
public final class RtpEndpoint implements RTP {
    private final World world;
    private final Path regionDir;
    private final int minSectionY;
    private final int maxSectionY;
    private final SafeSpotRules rules;
    private final int threads;
    private final int attempts;
    private final int centerX;
    private final int centerZ;
    private final int minRadius;
    private final int maxRadius;
    private final boolean honorBorder;
    private final ExecutorService pool;

    public RtpEndpoint(@NotNull RtpBuilder builder, @NotNull Path regionDir, @NotNull MotionCheck motionCheck) {
        this.world = builder.world();
        this.regionDir = regionDir;
        this.minSectionY = world.getMinHeight() >> 4;
        this.maxSectionY = (world.getMaxHeight() - 1) >> 4;
        this.rules = new SafeSpotRules(builder, motionCheck);
        this.threads = builder.threads();
        this.attempts = builder.attempts();
        this.centerX = builder.centerX();
        this.centerZ = builder.centerZ();
        this.minRadius = builder.minRadius();
        this.maxRadius = builder.maxRadius();
        this.honorBorder = builder.honorBorder();
        this.pool = Executors.newFixedThreadPool(threads);
    }

    @Override
    public @NotNull World world() {
        return world;
    }

    @Override
    public @NotNull SearchResult search() throws IOException {
        return new RtpSearch(regionDir, minSectionY, maxSectionY, rules, pool, threads).search(attempts, area());
    }

    @Override
    public @NotNull SearchArea area() {
        long reach = maxRadius > 0 ? maxRadius : Integer.MAX_VALUE;
        int minX = (int) Math.max(Integer.MIN_VALUE, centerX - reach);
        int maxX = (int) Math.min(Integer.MAX_VALUE, centerX + reach);
        int minZ = (int) Math.max(Integer.MIN_VALUE, centerZ - reach);
        int maxZ = (int) Math.min(Integer.MAX_VALUE, centerZ + reach);
        if (honorBorder) {
            WorldBorder border = ((CraftWorld) world).getHandle().getWorldBorder();
            minX = Math.max(minX, (int) Math.ceil(border.getMinX()));
            maxX = Math.min(maxX, (int) Math.floor(border.getMaxX()) - 1);
            minZ = Math.max(minZ, (int) Math.ceil(border.getMinZ()));
            maxZ = Math.min(maxZ, (int) Math.floor(border.getMaxZ()) - 1);
        }
        return new SearchArea(minX, maxX, minZ, maxZ, centerX, centerZ, minRadius);
    }

    @Override
    public boolean verify(@NotNull SafeSpot spot) {
        int chunkX = spot.x() >> 4;
        int chunkZ = spot.z() >> 4;
        LevelChunk chunk = ((CraftWorld) world).getHandle().getChunkIfLoaded(chunkX, chunkZ);
        if (chunk == null) {
            return true;
        }
        int minY = minSectionY << 4;
        int maxY = (maxSectionY << 4) + 15;
        return new SafeSpotFinder(minY, maxY, rules).accepts(new LiveChunkBlocks(chunk, chunkX, chunkZ, minY, maxY), chunkX, chunkZ, spot.x() & 15, spot.y() - 1, spot.z() & 15);
    }

    @Override
    public void close() {
        pool.shutdownNow();
    }
}
