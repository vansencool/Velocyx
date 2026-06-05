package net.vansencool.velocyx.config;

import net.vansencool.lsyaml.LSYAML;
import net.vansencool.lsyaml.node.MapNode;
import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.queue.QueueSettings;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Parsed Velocyx configuration.
 */
public final class VelocyxConfig {
    private final MapNode root;

    private VelocyxConfig(@NotNull MapNode root) {
        this.root = root;
    }

    /**
     * Configuration loaded from the plugin data folder, merged with the bundled default to fill new keys.
     */
    public static @NotNull VelocyxConfig load(@NotNull JavaPlugin plugin) {
        MapNode defaults = bundledDefault(plugin);
        Path file = plugin.getDataFolder().toPath().resolve("config.yml");
        if (!Files.exists(file)) {
            plugin.saveResource("config.yml", false);
            return new VelocyxConfig(defaults);
        }
        MapNode merged = LSYAML.merge(defaults, LSYAML.parseMapFile(file));
        try {
            LSYAML.writeToFile(merged, file);
        } catch (Exception failure) {
            Velocyx.LOGGER.warn("Could not write the merged config back to disk: {}", failure.toString());
        }
        return new VelocyxConfig(merged);
    }

    private static @NotNull MapNode bundledDefault(@NotNull JavaPlugin plugin) {
        try (InputStream in = plugin.getResource("config.yml")) {
            if (in == null) {
                return LSYAML.emptyMap();
            }
            return LSYAML.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException failure) {
            Velocyx.LOGGER.warn("Could not read the bundled config default: {}", failure.toString());
            return LSYAML.emptyMap();
        }
    }

    /**
     * Worker thread count shared by every endpoint.
     */
    public int threads() {
        return root.getInt("threads", 4);
    }

    /**
     * Whether players need permission unless a world overrides it.
     */
    public boolean requirePermission() {
        return root.getBoolean("require-permission", false);
    }

    /**
     * Whether the benchmark command is registered.
     */
    public boolean benchmark() {
        return root.getBoolean("benchmark", false);
    }

    /**
     * Spot queue configuration.
     */
    public @NotNull QueueSettings queue() {
        return QueueSettings.from(root.getMap("queue"));
    }

    /**
     * Message definitions keyed by name.
     */
    public @NotNull MapNode messages() {
        return root.getMap("messages");
    }

    /**
     * Per world rule definitions keyed by world name.
     */
    public @NotNull MapNode worlds() {
        return root.getMap("worlds");
    }
}
