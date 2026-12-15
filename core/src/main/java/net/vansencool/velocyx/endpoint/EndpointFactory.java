package net.vansencool.velocyx.endpoint;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.api.VelocyxAPI;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.spot.AdvancedRules;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.config.VelocyxConfig.WorldConfig;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Random teleport endpoints assembled from world configurations.
 */
public final class EndpointFactory {
    private EndpointFactory() {
    }

    /**
     * Endpoint for the named world, or null when disabled or unloaded.
     */
    public static @Nullable RTP create(@NotNull String worldName, @NotNull WorldConfig config) {
        if (!config.ENABLED) {
            return null;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            Velocyx.LOGGER.warn("World '{}' is configured for random teleport but is not loaded, skipping it.", worldName);
            return null;
        }
        return VelocyxAPI.builder()
                .at(world)
                .threads(VelocyxConfig.THREADS)
                .attempts(config.ATTEMPTS)
                .headroom(config.HEADROOM)
                .sampleStep(config.SAMPLE_STEP)
                .yRange(config.MIN_Y == null ? world.getMinHeight() : config.MIN_Y, config.MAX_Y == null ? world.getMaxHeight() - 1 : config.MAX_Y)
                .center(config.CENTER_X, config.CENTER_Z)
                .radius(config.MIN_RADIUS, config.MAX_RADIUS)
                .honorBorder(config.HONOR_WORLD_BORDER)
                .requireBelow(config.REQUIRED_BELOW.toArray(new Material[0]))
                .advanced(advanced(config))
                .build();
    }

    private static @NotNull AdvancedRules advanced(@NotNull WorldConfig config) {
        AdvancedRules rules = AdvancedRules.create();
        if (config.OPEN_AREA.SIZE > 0) {
            rules.openArea(config.OPEN_AREA.SIZE, config.OPEN_AREA.HEIGHT);
        }
        if (config.FLAT_AREA.SIZE > 0) {
            rules.flatArea(config.FLAT_AREA.SIZE, config.FLAT_AREA.MAX_DROP);
        }
        for (Map.Entry<Material, Integer> entry : config.BANNED.entrySet()) {
            rules.bannedNear(entry.getKey(), entry.getValue());
        }
        return rules;
    }
}
