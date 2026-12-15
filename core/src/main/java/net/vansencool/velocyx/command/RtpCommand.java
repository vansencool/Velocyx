package net.vansencool.velocyx.command;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.rtp.SearchResult;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.config.VelocyxConfig.WorldConfig;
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
    private static final int SEARCH_TRIES = 3;
    private final Map<String, Long> lastUse = new ConcurrentHashMap<>();

    public RtpCommand() {
        super("rtp", "Teleport to a safe random location.", "/rtp [world]", List.of());
    }

    private static boolean allowed(@NotNull Player player, @NotNull String worldName) {
        return player.hasPermission("velocyx.rtp") && player.hasPermission("velocyx.rtp." + worldName);
    }

    private static boolean usable(@NotNull RTP endpoint, @NotNull SafeSpot spot) {
        return endpoint.area().contains(spot.x(), spot.z()) && (!VelocyxConfig.RECHECK_BEFORE_TELEPORT || endpoint.verify(spot));
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("players only");
            return true;
        }
        String worldName = args.length > 0 ? args[0] : player.getWorld().getName();
        RTP endpoint = Velocyx.endpoints().get(worldName);
        WorldConfig world = VelocyxConfig.WORLDS.get(worldName);
        if (endpoint == null || world == null) {
            VelocyxConfig.MESSAGES.NO_WORLD.send(player);
            return true;
        }
        if (world.REQUIRE_PERMISSION && !allowed(player, worldName)) {
            VelocyxConfig.MESSAGES.NO_PERMISSION.send(player);
            return true;
        }
        int remaining = cooldownRemaining(player, worldName, world.COOLDOWN_SECONDS);
        if (remaining > 0) {
            VelocyxConfig.MESSAGES.COOLDOWN.send(player, "{seconds}", Integer.toString(remaining));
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
        while (queued != null && !usable(endpoint, queued)) {
            queued = Velocyx.queues().poll(worldName);
        }
        if (queued != null) {
            apply(player, worldName, endpoint, queued, 0.0);
            return;
        }
        search(player, worldName, endpoint, SEARCH_TRIES);
    }

    private void search(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint, int tries) {
        Velocyx velocyx = Velocyx.instance();
        velocyx.getServer().getScheduler().runTaskAsynchronously(velocyx, () -> {
            SearchResult result;
            long start = System.nanoTime();
            try {
                result = endpoint.search();
            } catch (Exception failure) {
                Velocyx.LOGGER.error("Random teleport failed for {}", player.getName(), failure);
                return;
            }
            double millis = (System.nanoTime() - start) / 1_000_000.0;
            velocyx.getServer().getScheduler().runTask(velocyx, () -> {
                if (!player.isOnline()) {
                    return;
                }
                SafeSpot spot = result.spot();
                if (spot != null && usable(endpoint, spot)) {
                    apply(player, worldName, endpoint, spot, millis);
                } else if (spot != null && tries > 1) {
                    search(player, worldName, endpoint, tries - 1);
                } else {
                    VelocyxConfig.MESSAGES.NO_SPOT.send(player);
                }
            });
        });
    }

    private void apply(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint, @NotNull SafeSpot spot, double millis) {
        lastUse.put(player.getUniqueId() + ":" + worldName, System.currentTimeMillis());
        player.teleportAsync(new Location(endpoint.world(), spot.centerX(), spot.y(), spot.centerZ()), TeleportCause.PLUGIN);
        VelocyxConfig.MESSAGES.TELEPORTED.send(player, "{x}", Integer.toString(spot.x()), "{y}", Integer.toString(spot.y()), "{z}", Integer.toString(spot.z()), "{ms}", String.format("%.2f", millis));
    }
}
