package net.vansencool.velocyx.rtp.builder;

import net.vansencool.velocyx.region.safespot.rules.AdvancedRules;
import net.vansencool.velocyx.region.safespot.rules.SafeSpotRules;
import net.vansencool.velocyx.rtp.RTP;
import org.bukkit.Material;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Fluent assembler for an {@link RTP} endpoint.
 */
public final class RtpBuilder {
    private final List<Material> banned = new ArrayList<>();
    private final List<Material> requiredBelow = new ArrayList<>();
    private @Nullable World world;
    private int headroom = 2;
    private int sampleStep = 4;
    private int threads = 4;
    private int attempts = 4096;
    private int minY = Integer.MIN_VALUE;
    private int maxY = Integer.MAX_VALUE;
    private @Nullable AdvancedRules advanced;

    /**
     * Target world whose region files are scanned.
     */
    public @NotNull RtpBuilder at(@NotNull World world) {
        this.world = world;
        return this;
    }

    /**
     * Materials that never qualify as a floor.
     */
    public @NotNull RtpBuilder ban(@NotNull Material @NotNull ... materials) {
        this.banned.addAll(List.of(materials));
        return this;
    }

    /**
     * Materials the floor must be one of, when non empty.
     */
    public @NotNull RtpBuilder requireBelow(@NotNull Material @NotNull ... materials) {
        this.requiredBelow.addAll(List.of(materials));
        return this;
    }

    /**
     * Air blocks required above the floor.
     */
    public @NotNull RtpBuilder headroom(int blocks) {
        this.headroom = blocks;
        return this;
    }

    /**
     * Column stride when scanning a chunk, rejecting chunks without an open sampled column.
     */
    public @NotNull RtpBuilder sampleStep(int step) {
        this.sampleStep = step;
        return this;
    }

    /**
     * Inclusive vertical bounds the floor must lie within.
     */
    public @NotNull RtpBuilder yRange(int minY, int maxY) {
        this.minY = minY;
        this.maxY = maxY;
        return this;
    }

    /**
     * Worker thread count for the scan.
     */
    public @NotNull RtpBuilder threads(int threads) {
        this.threads = threads;
        return this;
    }

    /**
     * Random chunk attempts before giving up.
     */
    public @NotNull RtpBuilder attempts(int attempts) {
        this.attempts = attempts;
        return this;
    }

    /**
     * Opt in stricter checks.
     */
    public @NotNull RtpBuilder advanced(@NotNull AdvancedRules advanced) {
        this.advanced = advanced;
        return this;
    }

    /**
     * Finalizes the endpoint.
     */
    public @NotNull RTP build() {
        return new RTP(Objects.requireNonNull(world, "world"), rules(), threads, attempts);
    }

    private @NotNull SafeSpotRules rules() {
        return SafeSpotRules.create()
                .banned(banned.toArray(new Material[0]))
                .requiredBelow(requiredBelow.toArray(new Material[0]))
                .headroom(headroom)
                .sampleStep(sampleStep)
                .yRange(minY, maxY)
                .advanced(advanced);
    }
}
