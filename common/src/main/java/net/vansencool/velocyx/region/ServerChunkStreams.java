package net.vansencool.velocyx.region;

import net.minecraft.world.level.chunk.storage.RegionFileVersion;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;

/**
 * Chunk stream decoder backed by the compression formats the server registers.
 */
public final class ServerChunkStreams implements ChunkStreams {

    @Override
    public @Nullable InputStream open(int compressionId, @NotNull InputStream raw) throws IOException {
        RegionFileVersion version = RegionFileVersion.fromId(compressionId);
        if (version == null || version == RegionFileVersion.VERSION_CUSTOM) {
            return null;
        }
        return version.wrap(raw);
    }
}
