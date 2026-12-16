package net.vansencool.velocyx;

import net.vansencool.lsyaml.logger.LSYAMLLogger;
import net.vansencool.velocyx.api.ApiRegistration;
import net.vansencool.velocyx.check.UntestedVersionCheck;
import net.vansencool.velocyx.command.RtpCommand;
import net.vansencool.velocyx.command.VelocyxCommand;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.endpoint.Endpoints;
import net.vansencool.velocyx.logging.VelocyxLogAdapter;
import net.vansencool.velocyx.nms.adapter.Adapters;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Velocyx plugin entry point.
 */
public final class Velocyx extends JavaPlugin {
    public static final Logger LOGGER = LoggerFactory.getLogger("Velocyx");
    private static Velocyx instance;

    /**
     * Plugin instance.
     */
    public static @NotNull Velocyx instance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        LSYAMLLogger.setAdapter(new VelocyxLogAdapter());
        ApiRegistration.register(Adapters.current());
        VelocyxConfig.load(this);
        Endpoints.rebuild();
        Bukkit.getCommandMap().register("velocyx", new RtpCommand());
        Bukkit.getCommandMap().register("velocyx", new VelocyxCommand());
        UntestedVersionCheck.run(Endpoints.all());
    }

    @Override
    public void onDisable() {
        ApiRegistration.unregister();
        Endpoints.close();
    }
}
