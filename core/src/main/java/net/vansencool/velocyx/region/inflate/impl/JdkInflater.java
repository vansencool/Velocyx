package net.vansencool.velocyx.region.inflate.impl;

import net.vansencool.velocyx.region.inflate.Inflater;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.zip.DataFormatException;

/**
 * Reusable per thread inflater backed by the standard library deflate decompressor.
 */
public final class JdkInflater implements Inflater {
    private final java.util.zip.Inflater inflater = new java.util.zip.Inflater();
    private byte[] scratch = new byte[1 << 18];

    @Override
    public int inflate(@NotNull ByteBuffer compressedIn) throws IOException {
        inflater.reset();
        inflater.setInput(compressedIn);
        int produced = 0;
        try {
            while (!inflater.finished()) {
                if (produced == scratch.length) {
                    grow(scratch.length * 2);
                }
                int written = inflater.inflate(scratch, produced, scratch.length - produced);
                if (written == 0 && inflater.needsInput()) {
                    throw new IOException("deflate stream exhausted before finishing");
                }
                produced += written;
            }
        } catch (DataFormatException failure) {
            throw new IOException("invalid deflate stream", failure);
        }
        return produced;
    }

    @Override
    public int copyStored(@NotNull ByteBuffer stored, int length) {
        if (scratch.length < length) {
            grow(Integer.highestOneBit(length - 1) << 1);
        }
        stored.get(scratch, 0, length);
        return length;
    }

    @Override
    public byte @NotNull [] scratch() {
        return scratch;
    }

    @Override
    public void close() {
        inflater.end();
    }

    private void grow(int capacity) {
        byte[] grown = new byte[capacity];
        System.arraycopy(scratch, 0, grown, 0, scratch.length);
        this.scratch = grown;
    }
}
