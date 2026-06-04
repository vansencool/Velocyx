package net.vansencool.velocyx.endpoint;

import net.vansencool.lsyaml.node.MapNode;
import org.jetbrains.annotations.NotNull;

/**
 * Per world command settings outside the search rules.
 */
public record WorldSettings(int cooldownSeconds, boolean requirePermission) {

    /**
     * Settings read from a world block, falling back to the global permission default.
     */
    public static @NotNull WorldSettings from(@NotNull MapNode block, boolean globalRequirePermission) {
        return new WorldSettings(block.getInt("cooldown-seconds", 0), block.getBoolean("require-permission", globalRequirePermission));
    }
}
