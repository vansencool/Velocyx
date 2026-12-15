package net.vansencool.velocyx.api;

import net.vansencool.velocyx.api.rtp.RtpBuilder;
import net.vansencool.velocyx.api.rtp.RtpFactory;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Entry point of the Velocyx random teleport API.
 */
public final class VelocyxAPI {
    private static @Nullable RtpFactory factory;

    private VelocyxAPI() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

    /**
     * Fresh random teleport endpoint assembler.
     */
    public static @NotNull RtpBuilder builder() {
        return new RtpBuilder();
    }

    /**
     * Factory of the running Velocyx plugin.
     */
    public static @NotNull RtpFactory factory() {
        RtpFactory current = factory;
        if (current == null) {
            throw new NotLoadedException();
        }
        return current;
    }

    @ApiStatus.Internal
    @SuppressWarnings("unused")
    private static void register(@NotNull RtpFactory installed) {
        factory = installed;
    }

    @ApiStatus.Internal
    @SuppressWarnings("unused")
    private static void unregister() {
        factory = null;
    }

    /**
     * Failure raised when the API is used while Velocyx is not loaded.
     */
    private static final class NotLoadedException extends IllegalStateException {
        private static final String MESSAGE = """
                The Velocyx API is not loaded yet.
                
                This usually means either:
                  a) the Velocyx plugin is not installed or failed to enable
                  b) your plugin does not declare a dependency on Velocyx
                  c) the API is used before Velocyx has enabled
                """;

        private NotLoadedException() {
            super(MESSAGE);
        }
    }
}
