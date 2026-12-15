package net.vansencool.velocyx.region.safespot.rules;

import net.minecraft.world.level.block.Block;
import net.vansencool.velocyx.api.rtp.RtpBuilder;
import net.vansencool.velocyx.api.spot.AdvancedRules;
import net.vansencool.velocyx.nms.motion.MotionCheck;
import org.bukkit.Material;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validation thresholds for a standing spot resolved to raw blocks.
 */
public final class SafeSpotRules {
    private final Set<Block> banned;
    private final Set<Block> requiredBelow;
    private final int headroom;
    private final int sampleStep;
    private final int minY;
    private final int maxY;
    private final MotionCheck motionCheck;
    private final List<ChunkCheck> checks;

    public SafeSpotRules(@NotNull RtpBuilder builder, @NotNull MotionCheck motionCheck) {
        this.motionCheck = motionCheck;
        this.banned = blocks(builder.banned());
        this.requiredBelow = blocks(builder.requiredBelow());
        this.headroom = Math.max(1, builder.headroom());
        this.sampleStep = Math.max(1, builder.sampleStep());
        this.minY = builder.minY();
        this.maxY = builder.maxY();
        AdvancedRules advanced = builder.advanced();
        this.checks = advanced == null ? List.of() : ChunkChecks.compile(advanced.rules(), motionCheck);
    }

    private static @NotNull Set<Block> blocks(@NotNull List<Material> materials) {
        Set<Block> out = new HashSet<>();
        for (Material material : materials) {
            out.add(CraftMagicNumbers.getBlock(material));
        }
        return out;
    }

    /**
     * Test of whether a block state stops movement.
     */
    public @NotNull MotionCheck motionCheck() {
        return motionCheck;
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
     * Stricter checks in order, empty when unused.
     */
    public @NotNull List<ChunkCheck> checks() {
        return checks;
    }
}
