package net.vansencool.velocyx.command;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.endpoint.Endpoints;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Admin command reloading the Velocyx configuration.
 */
public final class VelocyxCommand extends Command {
    private static final String PERMISSION = "velocyx.reload";

    public VelocyxCommand() {
        super("velocyx", "Reload the Velocyx configuration.", "/velocyx reload", List.of());
        setPermission(PERMISSION);
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!sender.hasPermission(PERMISSION)) {
            VelocyxConfig.MESSAGES.NO_PERMISSION.send(sender);
            return true;
        }
        if (args.length != 1 || !args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage("usage: " + getUsage());
            return true;
        }
        try {
            VelocyxConfig.reload();
            Endpoints.rebuild();
        } catch (RuntimeException failure) {
            Velocyx.LOGGER.error("Reloading the config failed, the previous settings stay active", failure);
            sender.sendMessage("reload failed, the previous settings stay active, see the console");
            return true;
        }
        VelocyxConfig.MESSAGES.RELOADED.send(sender);
        return true;
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
        if (args.length == 1 && sender.hasPermission(PERMISSION) && "reload".startsWith(args[0].toLowerCase(Locale.ROOT))) {
            return List.of("reload");
        }
        return List.of();
    }
}
