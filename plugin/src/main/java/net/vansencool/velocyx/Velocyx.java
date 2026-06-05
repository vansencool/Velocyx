package net.vansencool.velocyx;

import net.vansencool.lsyaml.node.MapNode;
import net.vansencool.velocyx.bench.VelocyxBenchCommand;
import net.vansencool.velocyx.bench.compare.ChunkLoadBenchCommand;
import net.vansencool.velocyx.command.RtpCommand;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.endpoint.EndpointFactory;
import net.vansencool.velocyx.endpoint.WorldSettings;
import net.vansencool.velocyx.message.Messages;
import net.vansencool.velocyx.queue.QueueManager;
import net.vansencool.velocyx.rtp.RTP;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Velocyx plugin entry point.
 */
public final class Velocyx extends JavaPlugin {
    public static final Logger LOGGER = LoggerFactory.getLogger("Velocyx");
    private static final Map<String, RTP> ENDPOINTS = new HashMap<>();
    private static final Map<String, WorldSettings> SETTINGS = new HashMap<>();
    private static Velocyx instance;
    private static VelocyxConfig config;
    private static Messages messages;
    private static QueueManager queues;

    /**
     * Plugin instance.
     */
    public static @NotNull Velocyx instance() {
        return instance;
    }

    /**
     * Per world spot queues.
     */
    public static @NotNull QueueManager queues() {
        return queues;
    }

    /**
     * Parsed configuration.
     */
    public static @NotNull VelocyxConfig config() {
        return config;
    }

    /**
     * Configured messages.
     */
    public static @NotNull Messages messages() {
        return messages;
    }

    /**
     * Endpoints registered per world name.
     */
    public static @NotNull Map<String, RTP> endpoints() {
        return ENDPOINTS;
    }

    /**
     * Command settings registered per world name.
     */
    public static @NotNull Map<String, WorldSettings> settings() {
        return SETTINGS;
    }

    @Override
    public void onEnable() {
        instance = this;
        config = VelocyxConfig.load(this);
        messages = Messages.from(config.messages());
        loadEndpoints();
        queues = new QueueManager(ENDPOINTS, config.queue());
        Bukkit.getCommandMap().register("velocyx", new RtpCommand());
        if (config.benchmark()) {
            Bukkit.getCommandMap().register("velocyx", new VelocyxBenchCommand());
            Bukkit.getCommandMap().register("velocyx", new ChunkLoadBenchCommand());
        }
    }

    @Override
    public void onDisable() {
        ENDPOINTS.values().forEach(RTP::close);
    }

    private void loadEndpoints() {
        MapNode worlds = config.worlds();
        int threads = config.threads();
        boolean requirePermission = config.requirePermission();
        for (String worldName : worlds.keys()) {
            MapNode block = worlds.getMap(worldName);
            if (block == null) {
                continue;
            }
            RTP endpoint = EndpointFactory.create(worldName, block, threads);
            if (endpoint != null) {
                ENDPOINTS.put(worldName, endpoint);
                SETTINGS.put(worldName, WorldSettings.from(block, requirePermission));
            }
        }
    }
}
