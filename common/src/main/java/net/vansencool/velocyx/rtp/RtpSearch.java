package net.vansencool.velocyx.rtp;

import net.vansencool.velocyx.api.rtp.SearchResult;
import net.vansencool.velocyx.api.rtp.area.SearchArea;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.region.ChunkStreams;
import net.vansencool.velocyx.region.RegionReader;
import net.vansencool.velocyx.region.ServerChunkStreams;
import net.vansencool.velocyx.region.inflate.Inflater;
import net.vansencool.velocyx.region.inflate.Inflaters;
import net.vansencool.velocyx.region.safespot.blocks.impl.FastChunkBlocks;
import net.vansencool.velocyx.region.safespot.finder.SafeSpotFinder;
import net.vansencool.velocyx.region.safespot.rules.SafeSpotRules;
import net.vansencool.velocyx.rtp.coord.RegionCoord;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Multithreaded scan of region files for a safe teleport spot over a shared worker pool.
 */
public final class RtpSearch {
    private static final ThreadLocal<Inflater> INFLATER = ThreadLocal.withInitial(Inflaters::create);
    private static final ChunkStreams STREAMS = new ServerChunkStreams();
    private final Path regionDir;
    private final int minSectionY;
    private final int maxSectionY;
    private final SafeSpotRules rules;
    private final ExecutorService pool;
    private final int threads;

    public RtpSearch(@NotNull Path regionDir, int minSectionY, int maxSectionY, @NotNull SafeSpotRules rules, @NotNull ExecutorService pool, int threads) {
        this.regionDir = regionDir;
        this.minSectionY = minSectionY;
        this.maxSectionY = maxSectionY;
        this.rules = rules;
        this.pool = pool;
        this.threads = threads;
    }

    private static int chunkLength(@NotNull RegionReader reader, int localX, int localZ, @NotNull Inflater inflater) {
        try {
            return reader.chunkBytes(localX, localZ, inflater);
        } catch (IOException failure) {
            return -1;
        }
    }

    private static void parseRegion(@NotNull String fileName, @NotNull List<RegionCoord> out) {
        if (!fileName.startsWith("r.") || !fileName.endsWith(".mca")) {
            return;
        }
        String[] parts = fileName.split("\\.");
        if (parts.length != 4) {
            return;
        }
        try {
            out.add(new RegionCoord(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
        } catch (NumberFormatException ignored) {
        }
    }

    private static void closeAll(@NotNull Map<RegionCoord, RegionReader> open) {
        for (RegionReader reader : open.values()) {
            if (reader == null) {
                continue;
            }
            try {
                reader.close();
            } catch (IOException ignored) {
            }
        }
    }

    /**
     * Scans random chunks inside the area across the pool, returning the first spot.
     */
    public @NotNull SearchResult search(int attempts, @NotNull SearchArea area) throws IOException {
        if (area.empty()) {
            return SearchResult.EMPTY;
        }
        List<RegionCoord> regions = listRegions(area);
        if (regions.isEmpty()) {
            return SearchResult.EMPTY;
        }
        SafeSpotFinder finder = new SafeSpotFinder(minSectionY << 4, (maxSectionY << 4) + 15, rules);
        AtomicReference<SafeSpot> found = new AtomicReference<>();
        Totals totals = new Totals();
        int attemptsPerThread = Math.max(1, attempts / threads);
        List<Future<?>> tasks = new ArrayList<>(threads);
        try {
            for (int t = 0; t < threads; t++) {
                tasks.add(pool.submit(() -> scan(regions, area, finder, found, totals, attemptsPerThread)));
            }
        } catch (RejectedExecutionException closed) {
            throw new IOException("endpoint closed", closed);
        }
        try {
            for (Future<?> task : tasks) {
                task.get();
            }
        } catch (Exception failure) {
            throw new IOException("scan failed", failure);
        }
        return new SearchResult(found.get(), totals.decoded.get(), totals.rejected.get(), totals.readNanos.get(), totals.decodeNanos.get(), totals.rejectedDecodeNanos.get());
    }

    private void scan(@NotNull List<RegionCoord> regions, @NotNull SearchArea area, @NotNull SafeSpotFinder finder, @NotNull AtomicReference<SafeSpot> found, @NotNull Totals totals, int attempts) {
        Map<RegionCoord, RegionReader> open = new HashMap<>();
        Inflater inflater = INFLATER.get();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int decoded = 0;
        int rejected = 0;
        long readNanos = 0;
        long decodeNanos = 0;
        long rejectedDecodeNanos = 0;
        try {
            for (int i = 0; i < attempts && found.get() == null; i++) {
                RegionCoord region = regions.get(random.nextInt(regions.size()));
                int baseX = region.x() << 5;
                int baseZ = region.z() << 5;
                int lowX = Math.max(0, area.minChunkX() - baseX);
                int lowZ = Math.max(0, area.minChunkZ() - baseZ);
                int localX = lowX + random.nextInt(Math.min(31, area.maxChunkX() - baseX) - lowX + 1);
                int localZ = lowZ + random.nextInt(Math.min(31, area.maxChunkZ() - baseZ) - lowZ + 1);
                int chunkX = baseX + localX;
                int chunkZ = baseZ + localZ;
                if (!area.overlapsChunk(chunkX, chunkZ)) {
                    continue;
                }
                RegionReader reader = reader(open, region);
                if (reader == null) {
                    continue;
                }
                long readStart = System.nanoTime();
                int length = chunkLength(reader, localX, localZ, inflater);
                long decodeStart = System.nanoTime();
                readNanos += decodeStart - readStart;
                if (length < 0) {
                    continue;
                }
                decoded++;
                FastChunkBlocks blocks = decode(inflater);
                long elapsed = System.nanoTime() - decodeStart;
                decodeNanos += elapsed;
                if (blocks == null) {
                    rejected++;
                    rejectedDecodeNanos += elapsed;
                    continue;
                }
                SafeSpot spot = finder.find(blocks, chunkX, chunkZ);
                if (spot != null && area.contains(spot.x(), spot.z())) {
                    found.compareAndSet(null, spot);
                    return;
                }
            }
        } finally {
            closeAll(open);
            totals.decoded.addAndGet(decoded);
            totals.rejected.addAndGet(rejected);
            totals.readNanos.addAndGet(readNanos);
            totals.decodeNanos.addAndGet(decodeNanos);
            totals.rejectedDecodeNanos.addAndGet(rejectedDecodeNanos);
        }
    }

    private @Nullable RegionReader reader(@NotNull Map<RegionCoord, RegionReader> open, @NotNull RegionCoord region) {
        RegionReader reader = open.get(region);
        if (reader != null || open.containsKey(region)) {
            return reader;
        }
        RegionReader opened = openReader(region);
        open.put(region, opened);
        return opened;
    }

    private @Nullable RegionReader openReader(@NotNull RegionCoord region) {
        try {
            return new RegionReader(regionDir.resolve("r." + region.x() + "." + region.z() + ".mca"), region.x(), region.z(), STREAMS);
        } catch (IOException failure) {
            return null;
        }
    }

    private @Nullable FastChunkBlocks decode(@NotNull Inflater inflater) {
        try {
            return FastChunkBlocks.decode(inflater.scratch(), minSectionY, maxSectionY);
        } catch (IOException failure) {
            return null;
        }
    }

    private @NotNull List<RegionCoord> listRegions(@NotNull SearchArea area) throws IOException {
        if (!Files.isDirectory(regionDir)) {
            return List.of();
        }
        List<RegionCoord> regions = new ArrayList<>();
        try (var stream = Files.list(regionDir)) {
            stream.forEach(path -> parseRegion(path.getFileName().toString(), regions));
        }
        regions.removeIf(region -> !area.overlapsRegion(region.x(), region.z()));
        return regions;
    }

    /**
     * Counters summed across the workers of one search.
     */
    private static final class Totals {
        private final AtomicInteger decoded = new AtomicInteger();
        private final AtomicInteger rejected = new AtomicInteger();
        private final AtomicLong readNanos = new AtomicLong();
        private final AtomicLong decodeNanos = new AtomicLong();
        private final AtomicLong rejectedDecodeNanos = new AtomicLong();
    }
}
