package net.vansencool.velocyx.rtp;

import net.vansencool.velocyx.region.RegionReader;
import net.vansencool.velocyx.region.inflate.Inflater;
import net.vansencool.velocyx.region.inflate.Inflaters;
import net.vansencool.velocyx.region.nbt.FastChunkBlocks;
import net.vansencool.velocyx.region.safespot.SafeSpot;
import net.vansencool.velocyx.region.safespot.finder.SafeSpotFinder;
import net.vansencool.velocyx.region.safespot.rules.SafeSpotRules;
import net.vansencool.velocyx.rtp.coord.RegionCoord;
import net.vansencool.velocyx.rtp.result.SearchResult;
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
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Multithreaded scan of region files for a safe teleport spot over a shared worker pool.
 */
public final class RtpSearch {
    private static final ThreadLocal<Inflater> INFLATER = ThreadLocal.withInitial(Inflaters::create);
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
     * Scans random chunks across the pool returning the first spot and total chunks decoded.
     */
    public @NotNull SearchResult search(int attempts) throws IOException {
        return search(attempts, false);
    }

    /**
     * Scans chunks across the pool, randomly or in sequential region order, returning the first spot.
     */
    public @NotNull SearchResult search(int attempts, boolean ordered) throws IOException {
        List<RegionCoord> regions = listRegions();
        if (regions.isEmpty()) {
            return new SearchResult(null, 0);
        }
        SafeSpotFinder finder = new SafeSpotFinder(minSectionY << 4, (maxSectionY << 4) + 15, rules);
        AtomicReference<SafeSpot> found = new AtomicReference<>();
        AtomicInteger scanned = new AtomicInteger();
        int attemptsPerThread = Math.max(1, attempts / threads);
        List<Future<?>> tasks = new ArrayList<>(threads);
        for (int t = 0; t < threads; t++) {
            int stripe = t;
            tasks.add(pool.submit(() -> {
                if (ordered) {
                    scanOrderedChunks(regions, finder, found, scanned, stripe, attemptsPerThread);
                } else {
                    scanRandomChunks(regions, finder, found, scanned, attemptsPerThread);
                }
            }));
        }
        try {
            for (Future<?> task : tasks) {
                task.get();
            }
        } catch (Exception failure) {
            throw new IOException("scan failed", failure);
        }
        return new SearchResult(found.get(), scanned.get());
    }

    private void scanOrderedChunks(@NotNull List<RegionCoord> regions, @NotNull SafeSpotFinder finder, @NotNull AtomicReference<SafeSpot> found, @NotNull AtomicInteger scanned, int stripe, int attempts) {
        Map<RegionCoord, RegionReader> open = new HashMap<>();
        Inflater inflater = INFLATER.get();
        long total = (long) regions.size() * 1024;
        int decoded = 0;
        try {
            for (int i = 0; i < attempts && found.get() == null; i++) {
                long global = (long) stripe + (long) i * threads;
                if (global >= total) {
                    break;
                }
                RegionCoord region = regions.get((int) (global / 1024));
                int slot = (int) (global % 1024);
                RegionReader reader = reader(open, region);
                if (reader == null) {
                    continue;
                }
                int localX = slot & 31;
                int localZ = slot >> 5;
                int length = chunkLength(reader, localX, localZ, inflater);
                if (length < 0) {
                    continue;
                }
                decoded++;
                FastChunkBlocks blocks = decode(inflater, length);
                if (blocks == null) {
                    continue;
                }
                SafeSpot spot = finder.find(blocks, (region.x() << 5) + localX, (region.z() << 5) + localZ);
                if (spot != null) {
                    found.compareAndSet(null, spot);
                    return;
                }
            }
        } finally {
            closeAll(open);
            scanned.addAndGet(decoded);
        }
    }

    private void scanRandomChunks(@NotNull List<RegionCoord> regions, @NotNull SafeSpotFinder finder, @NotNull AtomicReference<SafeSpot> found, @NotNull AtomicInteger scanned, int attempts) {
        Map<RegionCoord, RegionReader> open = new HashMap<>();
        Inflater inflater = INFLATER.get();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int decoded = 0;
        try {
            for (int i = 0; i < attempts && found.get() == null; i++) {
                RegionCoord region = regions.get(random.nextInt(regions.size()));
                RegionReader reader = reader(open, region);
                if (reader == null) {
                    continue;
                }
                int localX = random.nextInt(32);
                int localZ = random.nextInt(32);
                int length = chunkLength(reader, localX, localZ, inflater);
                if (length < 0) {
                    continue;
                }
                decoded++;
                FastChunkBlocks blocks = decode(inflater, length);
                if (blocks == null) {
                    continue;
                }
                SafeSpot spot = finder.find(blocks, (region.x() << 5) + localX, (region.z() << 5) + localZ);
                if (spot != null) {
                    found.compareAndSet(null, spot);
                    return;
                }
            }
        } finally {
            closeAll(open);
            scanned.addAndGet(decoded);
        }
    }

    private @Nullable RegionReader reader(@NotNull Map<RegionCoord, RegionReader> open, @NotNull RegionCoord region) {
        RegionReader reader = open.get(region);
        if (reader != null || open.containsKey(region)) {
            return reader;
        }
        try {
            reader = new RegionReader(regionDir.resolve("r." + region.x() + "." + region.z() + ".mca"), region.x(), region.z());
        } catch (IOException ignored) {
            reader = null;
        }
        open.put(region, reader);
        return reader;
    }

    private @Nullable FastChunkBlocks decode(@NotNull Inflater inflater, int length) {
        try {
            return FastChunkBlocks.decode(inflater.scratch(), length, minSectionY, maxSectionY);
        } catch (IOException failure) {
            return null;
        }
    }

    private @NotNull List<RegionCoord> listRegions() throws IOException {
        if (!Files.isDirectory(regionDir)) {
            return List.of();
        }
        List<RegionCoord> regions = new ArrayList<>();
        try (var stream = Files.list(regionDir)) {
            stream.forEach(path -> parseRegion(path.getFileName().toString(), regions));
        }
        return regions;
    }
}
