package net.vansencool.velocyx.api.rtp;

import org.jetbrains.annotations.NotNull;

/**
 * Creator of random teleport endpoints from assembled settings.
 */
public interface RtpFactory {

    /**
     * Endpoint configured by the builder.
     */
    @NotNull RTP create(@NotNull RtpBuilder builder);
}
