package net.vansencool.velocyx.region.inflate;

import net.vansencool.velocyx.region.inflate.impl.JdkInflater;
import net.vansencool.velocyx.region.inflate.impl.LibdeflateInflater;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Factory choosing the native libdeflate inflater when available and the standard library inflater otherwise.
 */
public final class Inflaters {
    private static final Logger LOGGER = LoggerFactory.getLogger("Velocyx");
    private static final boolean NATIVE = probeNative();

    private Inflaters() {
    }

    /**
     * Fresh inflater for one worker thread.
     */
    public static @NotNull Inflater create() {
        return NATIVE ? new LibdeflateInflater() : new JdkInflater();
    }

    private static boolean probeNative() {
        try {
            new LibdeflateInflater().close();
            return true;
        } catch (Throwable failure) {
            LOGGER.warn("Native libdeflate unavailable, falling back to the standard inflater. Velocyx is not running at full speed: {}", failure.toString());
            return false;
        }
    }
}
