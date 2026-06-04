package net.vansencool.velocyx.region.inflate;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * Decompressor that inflates a zlib chunk payload into a reusable heap scratch buffer.
 */
public interface Inflater extends AutoCloseable {

    /**
     * Inflates the zlib buffer into the scratch buffer returning the produced byte count.
     */
    int inflate(@NotNull ByteBuffer compressedIn) throws IOException;

    /**
     * Copies an uncompressed payload into the scratch buffer returning its length.
     */
    int copyStored(@NotNull ByteBuffer stored, int length);

    /**
     * Reusable heap buffer holding the most recent decompressed payload.
     */
    byte @NotNull [] scratch();

    @Override
    void close();
}
