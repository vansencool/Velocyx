package net.vansencool.velocyx;

import net.vansencool.lsyaml.logger.LSYAMLLogger;
import net.vansencool.velocyx.api.ApiRegistration;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.check.UntestedVersionCheck;
import net.vansencool.velocyx.command.RtpCommand;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.config.VelocyxConfig.WorldConfig;
import net.vansencool.velocyx.endpoint.EndpointFactory;
import net.vansencool.velocyx.logging.VelocyxLogAdapter;
import net.vansencool.velocyx.nms.adapter.Adapters;
import net.vansencool.velocyx.queue.QueueManager;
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
    private static Velocyx instance;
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
     * Endpoints registered per world name.
     */
    public static @NotNull Map<String, RTP> endpoints() {
        return ENDPOINTS;
    }

    @Override
    public void onEnable() {
        instance = this;
        LSYAMLLogger.setAdapter(new VelocyxLogAdapter());
        ApiRegistration.register(Adapters.current());
        VelocyxConfig.load(this);
        for (Map.Entry<String, WorldConfig> entry : VelocyxConfig.WORLDS.entrySet()) {
            RTP endpoint = EndpointFactory.create(entry.getKey(), entry.getValue());
            if (endpoint != null) {
                ENDPOINTS.put(entry.getKey(), endpoint);
            }
        }
        queues = new QueueManager(ENDPOINTS);
        Bukkit.getCommandMap().register("velocyx", new RtpCommand());        UntestedVersionCheck.run(ENDPOINTS);
    }

    @Override
    public void onDisable() {
        ApiRegistration.unregister();
        ENDPOINTS.values().forEach(RTP::close);
    }
}
