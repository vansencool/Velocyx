package net.vansencool.velocyx.region.inflate.impl;

import net.vansencool.velocyx.region.inflate.Inflater;
import org.jetbrains.annotations.NotNull;

import java.nio.ByteBuffer;

/**
 * Inflater placeholder for runtimes without the foreign function interface, replaced on Java 22 and above.
 */
public final class LibdeflateInflater implements Inflater {

    public LibdeflateInflater() {
        throw new UnsupportedOperationException("libdeflate requires Java 22 or above");
    }

    @Override
    public int inflate(@NotNull ByteBuffer compressedIn) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int copyStored(@NotNull ByteBuffer stored, int length) {
        throw new UnsupportedOperationException();
    }

    @Override
    public byte @NotNull [] scratch() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void close() {
        throw new UnsupportedOperationException();
    }
}
