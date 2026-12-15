package net.vansencool.velocyx.api.rtp;

import net.vansencool.velocyx.api.VelocyxAPI;
import net.vansencool.velocyx.api.spot.AdvancedRules;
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
@SuppressWarnings({"unused", "UnusedReturnValue"})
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
    private int centerX;
    private int centerZ;
    private int minRadius;
    private int maxRadius;
    private boolean honorBorder = true;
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
     * Block column the radius is measured from.
     */
    public @NotNull RtpBuilder center(int x, int z) {
        this.centerX = x;
        this.centerZ = z;
        return this;
    }

    /**
     * Inclusive square distance band from the center, where a max of zero is unbounded.
     */
    public @NotNull RtpBuilder radius(int min, int max) {
        this.minRadius = min;
        this.maxRadius = max;
        return this;
    }

    /**
     * Whether spots must lie fully inside the world border.
     */
    public @NotNull RtpBuilder honorBorder(boolean honor) {
        this.honorBorder = honor;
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
        Objects.requireNonNull(world, "world");
        return VelocyxAPI.factory().create(this);
    }

    /**
     * Target world.
     */
    public @NotNull World world() {
        return Objects.requireNonNull(world, "world");
    }

    /**
     * Materials that never qualify as a floor.
     */
    public @NotNull List<Material> banned() {
        return List.copyOf(banned);
    }

    /**
     * Materials the floor must be one of, empty when unrestricted.
     */
    public @NotNull List<Material> requiredBelow() {
        return List.copyOf(requiredBelow);
    }

    /**
     * Air blocks required above the floor.
     */
    public int headroom() {
        return headroom;
    }

    /**
     * Column stride when scanning a chunk.
     */
    public int sampleStep() {
        return sampleStep;
    }

    /**
     * Worker thread count.
     */
    public int threads() {
        return threads;
    }

    /**
     * Random chunk attempts.
     */
    public int attempts() {
        return attempts;
    }

    /**
     * Lowest floor Y allowed.
     */
    public int minY() {
        return minY;
    }

    /**
     * Highest floor Y allowed.
     */
    public int maxY() {
        return maxY;
    }

    /**
     * Center block X.
     */
    public int centerX() {
        return centerX;
    }

    /**
     * Center block Z.
     */
    public int centerZ() {
        return centerZ;
    }

    /**
     * Inner square distance from the center.
     */
    public int minRadius() {
        return minRadius;
    }

    /**
     * Outer square distance from the center, zero when unbounded.
     */
    public int maxRadius() {
        return maxRadius;
    }

    /**
     * Whether spots must lie fully inside the world border.
     */
    public boolean honorBorder() {
        return honorBorder;
    }

    /**
     * Stricter checks, null when unused.
     */
    public @Nullable AdvancedRules advanced() {
        return advanced;
    }
}
