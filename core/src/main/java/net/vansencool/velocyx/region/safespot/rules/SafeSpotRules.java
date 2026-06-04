package net.vansencool.velocyx.region.safespot.rules;

import net.minecraft.world.level.block.Block;
import org.bukkit.Material;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Fluent validation thresholds for a standing spot.
 */
public final class SafeSpotRules {
    private final Set<Block> banned = new HashSet<>();
    private final Set<Block> requiredBelow = new HashSet<>();
    private int headroom = 2;
    private int sampleStep = 1;
    private int minY = Integer.MIN_VALUE;
    private int maxY = Integer.MAX_VALUE;
    private @Nullable AdvancedRules advanced;

    private SafeSpotRules() {
    }

    /**
     * Fresh rule assembler with default headroom of two and no block filters.
     */
    public static @NotNull SafeSpotRules create() {
        return new SafeSpotRules();
    }

    /**
     * Materials that never qualify as a floor.
     */
    public @NotNull SafeSpotRules banned(@NotNull Material @NotNull ... materials) {
        for (Material material : materials) {
            this.banned.add(CraftMagicNumbers.getBlock(material));
        }
        return this;
    }

    /**
     * Materials the floor must be one of, when non empty.
     */
    public @NotNull SafeSpotRules requiredBelow(@NotNull Material @NotNull ... materials) {
        for (Material material : materials) {
            this.requiredBelow.add(CraftMagicNumbers.getBlock(material));
        }
        return this;
    }

    /**
     * Air blocks required above the floor.
     */
    public @NotNull SafeSpotRules headroom(int blocks) {
        this.headroom = Math.max(1, blocks);
        return this;
    }

    /**
     * Column stride when scanning a chunk, where one checks every column.
     */
    public @NotNull SafeSpotRules sampleStep(int step) {
        this.sampleStep = Math.max(1, step);
        return this;
    }

    /**
     * Inclusive vertical bounds the floor must lie within.
     */
    public @NotNull SafeSpotRules yRange(int minY, int maxY) {
        this.minY = minY;
        this.maxY = maxY;
        return this;
    }

    /**
     * Opt in stricter checks, null when unused for the fast path.
     */
    public @NotNull SafeSpotRules advanced(@Nullable AdvancedRules advanced) {
        this.advanced = advanced;
        return this;
    }

    /**
     * Banned floor blocks.
     */
    public @NotNull Set<Block> banned() {
        return banned;
    }

    /**
     * Allowed floor blocks, empty when unrestricted.
     */
    public @NotNull Set<Block> requiredBelow() {
        return requiredBelow;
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
     * Stricter checks, null when unused.
     */
    public @Nullable AdvancedRules advanced() {
        return advanced;
    }
}
