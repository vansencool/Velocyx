package net.vansencool.velocyx.region;

import net.vansencool.velocyx.region.inflate.Inflater;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Memory mapped Anvil region file safe for concurrent reads, decoding chunk payloads through a caller supplied inflater.
 */
public final class RegionReader implements AutoCloseable {
    private static final int SECTOR_BYTES = 4096;
    private static final int CHUNK_HEADER_BYTES = 5;
    private static final int EXTERNAL_STREAM_FLAG = 128;
    private static final int COMPRESSION_DEFLATE = 2;
    private static final int COMPRESSION_NONE = 3;
    private final Path regionDir;
    private final int regionX;
    private final int regionZ;
    private final ChunkStreams streams;
    private final FileChannel channel;
    private final MappedByteBuffer mapped;
    private final int[] offsets = new int[1024];

    public RegionReader(@NotNull Path regionPath, int regionX, int regionZ, @NotNull ChunkStreams streams) throws IOException {
        this.regionDir = regionPath.toAbsolutePath().getParent();
        this.regionX = regionX;
        this.regionZ = regionZ;
        this.streams = streams;
        this.channel = FileChannel.open(regionPath, StandardOpenOption.READ);
        this.mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0L, channel.size());
        for (int i = 0; i < 1024; i++) {
            offsets[i] = mapped.getInt(i * 4);
        }
    }

    /**
     * Decompressed chunk NBT bytes into the inflater scratch, returning the byte count, or -1 when absent or undecodable.
     */
    public int chunkBytes(int regionLocalX, int regionLocalZ, @NotNull Inflater inflater) throws IOException {
        int packed = offsets[regionLocalX + regionLocalZ * 32];
        if (packed == 0) {
            return -1;
        }
        int chunkStart = (packed >>> 8) * SECTOR_BYTES;
        int sectorsByteLen = (packed & 0xFF) * SECTOR_BYTES;
        if (chunkStart + CHUNK_HEADER_BYTES > mapped.limit()) {
            return -1;
        }
        int payloadLength = mapped.getInt(chunkStart);
        int compression = mapped.get(chunkStart + 4) & 0xFF;
        if (payloadLength <= 0) {
            return -1;
        }
        if ((compression & EXTERNAL_STREAM_FLAG) != 0) {
            Path external = regionDir.resolve("c." + ((regionX << 5) + regionLocalX) + "." + ((regionZ << 5) + regionLocalZ) + ".mcc");
            if (!Files.isRegularFile(external)) {
                return -1;
            }
            return decompress(compression & ~EXTERNAL_STREAM_FLAG, ByteBuffer.wrap(Files.readAllBytes(external)), inflater);
        }
        int streamLength = payloadLength - 1;
        if (streamLength > sectorsByteLen - CHUNK_HEADER_BYTES) {
            throw new IOException("declared chunk size exceeds sector allocation");
        }
        if (chunkStart + CHUNK_HEADER_BYTES + streamLength > mapped.limit()) {
            throw new IOException("chunk record runs past the end of the region file");
        }
        ByteBuffer view = mapped.duplicate();
        view.limit(chunkStart + CHUNK_HEADER_BYTES + streamLength).position(chunkStart + CHUNK_HEADER_BYTES);
        return decompress(compression, view, inflater);
    }

    private int decompress(int compression, @NotNull ByteBuffer payload, @NotNull Inflater inflater) throws IOException {
        if (compression == COMPRESSION_NONE) {
            return inflater.copyStored(payload, payload.remaining());
        }
        if (compression == COMPRESSION_DEFLATE) {
            return inflater.inflate(payload);
        }
        byte[] raw = new byte[payload.remaining()];
        payload.get(raw);
        try (InputStream decoded = streams.open(compression, new ByteArrayInputStream(raw))) {
            if (decoded == null) {
                return -1;
            }
            byte[] bytes = decoded.readAllBytes();
            return inflater.copyStored(ByteBuffer.wrap(bytes), bytes.length);
        }
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }
}
