package net.vansencool.velocyx.region.inflate.impl;

import net.vansencool.velocyx.region.inflate.Inflater;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteBuffer;

/**
 * Reusable per thread inflater holding one native libdeflate decompressor and a heap scratch buffer.
 */
public final class LibdeflateInflater implements Inflater {
    private static final long INITIAL_OUTPUT_BYTES = 256L * 1024L;
    private static final long MAX_OUTPUT_BYTES = 16L * 1024L * 1024L;
    private final MemorySegment decompressor;
    private final Arena arena = Arena.ofShared();
    private final MemorySegment actualInRet;
    private final MemorySegment actualOutRet;
    private MemorySegment outputBuffer;
    private byte[] scratch = new byte[1 << 18];

    public LibdeflateInflater() {
        this.decompressor = Libdeflate.allocDecompressor();
        this.outputBuffer = arena.allocate(INITIAL_OUTPUT_BYTES);
        this.actualInRet = arena.allocate(ValueLayout.JAVA_LONG);
        this.actualOutRet = arena.allocate(ValueLayout.JAVA_LONG);
    }

    /**
     * Reusable heap buffer holding the most recent decompressed payload.
     */
    @Override
    public byte @NotNull [] scratch() {
        return scratch;
    }

    /**
     * Inflates the zlib buffer into the scratch buffer returning the produced byte count.
     */
    @Override
    public int inflate(@NotNull ByteBuffer compressedIn) throws IOException {
        int compressedLen = compressedIn.remaining();
        MemorySegment source = MemorySegment.ofBuffer(compressedIn);
        while (true) {
            int result = Libdeflate.zlibDecompressEx(decompressor, source, compressedLen, outputBuffer, outputBuffer.byteSize(), actualInRet, actualOutRet);
            if (result == Libdeflate.RESULT_SUCCESS) {
                int actualOut = (int) actualOutRet.get(ValueLayout.JAVA_LONG, 0L);
                ensureScratch(actualOut);
                MemorySegment.copy(outputBuffer, ValueLayout.JAVA_BYTE, 0L, scratch, 0, actualOut);
                return actualOut;
            }
            if (result == Libdeflate.RESULT_INSUFFICIENT_SPACE) {
                long grown = outputBuffer.byteSize() * 2L;
                if (grown > MAX_OUTPUT_BYTES) {
                    throw new IOException("libdeflate output exceeded max " + MAX_OUTPUT_BYTES + " bytes");
                }
                this.outputBuffer = arena.allocate(grown);
                continue;
            }
            throw new IOException("libdeflate failed with result code " + result);
        }
    }

    /**
     * Copies an uncompressed payload into the scratch buffer returning its length.
     */
    @Override
    public int copyStored(@NotNull ByteBuffer stored, int length) {
        ensureScratch(length);
        stored.get(scratch, 0, length);
        return length;
    }

    private void ensureScratch(int length) {
        if (scratch.length < length) {
            this.scratch = new byte[Integer.highestOneBit(length - 1) << 1];
        }
    }

    @Override
    public void close() {
        Libdeflate.freeDecompressor(decompressor);
        arena.close();
    }
}
