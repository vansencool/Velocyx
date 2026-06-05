package net.vansencool.velocyx.queue;

import net.vansencool.lsyaml.node.MapNode;
import org.jetbrains.annotations.NotNull;

/**
 * Parsed spot queue configuration.
 */
public record QueueSettings(boolean enabled, int size, @NotNull RefillMode mode, int atOrBelow, int afterTeleports) {

    /**
     * Settings read from the queue section.
     */
    public static @NotNull QueueSettings from(@NotNull MapNode section) {
        MapNode refill = section.getMap("refill");
        RefillMode mode = "every".equalsIgnoreCase(refill.getString("mode", "threshold")) ? RefillMode.EVERY : RefillMode.THRESHOLD;
        return new QueueSettings(section.getBoolean("enabled", false), section.getInt("size", 10), mode, refill.getInt("at-or-below", 4), refill.getInt("after-teleports", 2));
    }
}
