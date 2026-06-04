package net.vansencool.velocyx.endpoint;

import net.vansencool.lsyaml.node.ListNode;
import net.vansencool.lsyaml.node.MapNode;
import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.region.safespot.rules.AdvancedRules;
import net.vansencool.velocyx.rtp.RTP;
import net.vansencool.velocyx.rtp.builder.RtpBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Random teleport endpoints assembled from world configuration blocks.
 */
public final class EndpointFactory {
    private EndpointFactory() {
    }

    /**
     * Endpoint for the named world, or null when disabled, missing, or unloaded.
     */
    public static @Nullable RTP create(@NotNull String worldName, @NotNull MapNode block, int threads) {
        if (!block.getBoolean("enabled", true)) {
            return null;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            Velocyx.LOGGER.warn("World '{}' is configured for random teleport but is not loaded, skipping it.", worldName);
            return null;
        }
        RtpBuilder builder = RTP.builder()
                .at(world)
                .threads(threads)
                .attempts(block.getInt("attempts", 4096))
                .headroom(block.getInt("headroom", 2))
                .sampleStep(block.getInt("sample-step", 1))
                .yRange(block.getInt("min-y", world.getMinHeight()), block.getInt("max-y", world.getMaxHeight() - 1))
                .requireBelow(materials(worldName, block.getList("required-below")));
        builder.advanced(advanced(worldName, block));
        return builder.build();
    }

    private static @NotNull AdvancedRules advanced(@NotNull String worldName, @NotNull MapNode block) {
        AdvancedRules rules = AdvancedRules.create();
        MapNode open = block.getMap("open-area");
        if (open != null && open.getInt("size", 0) > 0) {
            rules.openArea(open.getInt("size", 0), open.getInt("height", 2));
        }
        MapNode flat = block.getMap("flat-area");
        if (flat != null && flat.getInt("size", 0) > 0) {
            rules.flatArea(flat.getInt("size", 0), flat.getInt("max-drop", 0));
        }
        MapNode banned = block.getMap("banned");
        if (banned != null) {
            for (String name : banned.keys()) {
                Material material = Material.matchMaterial(name);
                if (material == null || !material.isBlock()) {
                    Velocyx.LOGGER.warn("Unknown banned block '{}' for world '{}', skipping it.", name, worldName);
                    continue;
                }
                rules.bannedNear(material, banned.getInt(name, 0));
            }
        }
        return rules;
    }

    private static @NotNull Material @NotNull [] materials(@NotNull String worldName, @Nullable ListNode list) {
        if (list == null) {
            return new Material[0];
        }
        Material[] out = new Material[list.size()];
        int count = 0;
        for (int i = 0; i < list.size(); i++) {
            String name = list.getString(i);
            Material material = Material.matchMaterial(name);
            if (material == null) {
                Velocyx.LOGGER.warn("Unknown required block '{}' for world '{}', skipping it.", name, worldName);
                continue;
            }
            out[count++] = material;
        }
        return count == out.length ? out : Arrays.copyOf(out, count);
    }
}
