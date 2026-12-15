package net.vansencool.velocyx.region.inflate;

import net.vansencool.velocyx.region.inflate.impl.JavaLibdeflateInflater;
import net.vansencool.velocyx.region.inflate.impl.JdkInflater;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.Deflater;

/**
 * Factory choosing the Java libdeflate inflater when it works and the standard library inflater otherwise.
 */
public final class Inflaters {
    private static final Logger LOGGER = LoggerFactory.getLogger("Velocyx");
    private static final boolean LIBDEFLATE = probe();

    private Inflaters() {
    }

    /**
     * Fresh inflater for one worker thread.
     */
    public static @NotNull Inflater create() {
        return LIBDEFLATE ? new JavaLibdeflateInflater() : new JdkInflater();
    }

    private static boolean probe() {
        byte[] sample = "Velocyx inflater probe ".repeat(256).getBytes(StandardCharsets.UTF_8);
        Deflater deflater = new Deflater();
        deflater.setInput(sample);
        deflater.finish();
        byte[] compressed = new byte[sample.length];
        int length = deflater.deflate(compressed);
        deflater.end();
        try (JavaLibdeflateInflater inflater = new JavaLibdeflateInflater()) {
            int produced = inflater.inflate(ByteBuffer.wrap(compressed, 0, length));
            if (Arrays.equals(inflater.scratch(), 0, produced, sample, 0, sample.length)) {
                return true;
            }
            LOGGER.warn("Java libdeflate produced wrong output, falling back to the standard inflater");
            return false;
        } catch (Throwable failure) {
            LOGGER.warn("Java libdeflate unavailable, falling back to the standard inflater: {}", failure.toString());
            return false;
        }
    }
}
