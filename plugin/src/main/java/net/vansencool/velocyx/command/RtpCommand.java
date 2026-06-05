package net.vansencool.velocyx.command;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.endpoint.WorldSettings;
import net.vansencool.velocyx.region.safespot.SafeSpot;
import net.vansencool.velocyx.rtp.RTP;
import net.vansencool.velocyx.rtp.result.SearchResult;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Command teleporting a player through a configured random teleport endpoint.
 */
public final class RtpCommand extends Command {
    private final Map<String, Long> lastUse = new ConcurrentHashMap<>();

    public RtpCommand() {
        super("rtp", "Teleport to a safe random location.", "/rtp [world]", List.of());
    }

    private static boolean allowed(@NotNull Player player, @NotNull String worldName) {
        return player.hasPermission("velocyx.rtp") && player.hasPermission("velocyx.rtp." + worldName);
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("players only");
            return true;
        }
        String worldName = args.length > 0 ? args[0] : player.getWorld().getName();
        RTP endpoint = Velocyx.endpoints().get(worldName);
        WorldSettings worldSettings = Velocyx.settings().get(worldName);
        if (endpoint == null || worldSettings == null) {
            Velocyx.messages().get("no-world").send(player);
            return true;
        }
        if (worldSettings.requirePermission() && !allowed(player, worldName)) {
            Velocyx.messages().get("no-permission").send(player);
            return true;
        }
        int remaining = cooldownRemaining(player, worldName, worldSettings.cooldownSeconds());
        if (remaining > 0) {
            Velocyx.messages().get("cooldown").send(player, "{seconds}", Integer.toString(remaining));
            return true;
        }
        teleport(player, worldName, endpoint);
        return true;
    }

    private int cooldownRemaining(@NotNull Player player, @NotNull String worldName, int cooldown) {
        if (cooldown <= 0 || player.hasPermission("velocyx.bypass.cooldown." + worldName)) {
            return 0;
        }
        Long last = lastUse.get(player.getUniqueId() + ":" + worldName);
        if (last == null) {
            return 0;
        }
        long elapsed = (System.currentTimeMillis() - last) / 1000L;
        return elapsed >= cooldown ? 0 : (int) (cooldown - elapsed);
    }

    private void teleport(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint) {
        SafeSpot queued = Velocyx.queues().poll(worldName);
        if (queued != null) {
            apply(player, worldName, endpoint, queued, 0.0);
            return;
        }
        Velocyx velocyx = Velocyx.instance();
        velocyx.getServer().getScheduler().runTaskAsynchronously(velocyx, () -> {
            try {
                long start = System.nanoTime();
                SearchResult result = endpoint.search();
                double millis = (System.nanoTime() - start) / 1_000_000.0;
                if (result.spot() == null) {
                    Velocyx.messages().get("no-spot").send(player);
                    return;
                }
                apply(player, worldName, endpoint, result.spot(), millis);
            } catch (Exception failure) {
                Velocyx.LOGGER.error("Random teleport failed for {}", player.getName(), failure);
            }
        });
    }

    private void apply(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint, @NotNull SafeSpot spot, double millis) {
        lastUse.put(player.getUniqueId() + ":" + worldName, System.currentTimeMillis());
        player.teleportAsync(new Location(endpoint.world(), spot.centerX(), spot.y(), spot.centerZ()), TeleportCause.PLUGIN);
        Velocyx.messages().get("teleported").send(player, "{x}", Integer.toString(spot.x()), "{y}", Integer.toString(spot.y()), "{z}", Integer.toString(spot.z()), "{ms}", String.format("%.2f", millis));
    }
}
