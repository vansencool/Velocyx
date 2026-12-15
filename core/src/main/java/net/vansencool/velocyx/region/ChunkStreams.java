package net.vansencool.velocyx.region;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;

/**
 * Decoder of chunk payloads in compression formats the region reader does not decode itself.
 */
public interface ChunkStreams {

    /**
     * Stream decoding the raw payload of the compression id, or null when the server cannot decode it.
     */
    @Nullable InputStream open(int compressionId, @NotNull InputStream raw) throws IOException;
}
