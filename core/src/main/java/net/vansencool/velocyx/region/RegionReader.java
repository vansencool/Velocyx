package net.vansencool.velocyx.region;

import net.vansencool.velocyx.region.inflate.Inflater;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Memory mapped Anvil region file safe for concurrent reads, decoding chunk payloads through a caller supplied inflater.
 */
public final class RegionReader implements AutoCloseable {
    private static final int SECTOR_BYTES = 4096;
    private static final int CHUNK_HEADER_BYTES = 5;
    private static final int EXTERNAL_STREAM_FLAG = 128;
    private static final byte COMPRESSION_DEFLATE = 2;
    private static final byte COMPRESSION_NONE = 3;
    private final int regionX;
    private final int regionZ;
    private final FileChannel channel;
    private final MappedByteBuffer mapped;
    private final int[] offsets = new int[1024];

    public RegionReader(@NotNull Path regionPath, int regionX, int regionZ) throws IOException {
        this.regionX = regionX;
        this.regionZ = regionZ;
        this.channel = FileChannel.open(regionPath, StandardOpenOption.READ);
        this.mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0L, channel.size());
        for (int i = 0; i < 1024; i++) {
            offsets[i] = mapped.getInt(i * 4);
        }
    }

    /**
     * Region X in region units.
     */
    public int regionX() {
        return regionX;
    }

    /**
     * Region Z in region units.
     */
    public int regionZ() {
        return regionZ;
    }

    /**
     * Decompressed chunk NBT bytes into the inflater scratch, returning the byte count, or -1 when absent.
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
        byte compression = mapped.get(chunkStart + 4);
        if (payloadLength <= 0) {
            return -1;
        }
        int streamLength = payloadLength - 1;
        if ((compression & EXTERNAL_STREAM_FLAG) != 0) {
            throw new IOException("external chunk file not supported");
        }
        if (streamLength > sectorsByteLen - CHUNK_HEADER_BYTES) {
            throw new IOException("declared chunk size exceeds sector allocation");
        }
        return decompress(compression, chunkStart + CHUNK_HEADER_BYTES, streamLength, inflater);
    }

    private int decompress(byte compression, int sliceStart, int compressedLen, @NotNull Inflater inflater) throws IOException {
        ByteBuffer view = mapped.duplicate();
        view.limit(sliceStart + compressedLen).position(sliceStart);
        if (compression == COMPRESSION_NONE) {
            return inflater.copyStored(view, compressedLen);
        }
        if (compression != COMPRESSION_DEFLATE) {
            throw new IOException("unsupported compression id " + compression);
        }
        return inflater.inflate(view);
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }
}
