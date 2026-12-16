package net.vansencool.velocyx.command;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.rtp.SearchResult;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.config.VelocyxConfig.WorldConfig;
import net.vansencool.velocyx.endpoint.Endpoints;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

    private static void onPlayer(@NotNull Player player, @NotNull Runnable task) {
        player.getScheduler().run(Velocyx.instance(), scheduled -> task.run(), null);
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("players only");
            return true;
        }
        String worldName = args.length > 0 ? Endpoints.resolve(args[0]) : player.getWorld().getName();
        RTP endpoint = Endpoints.all().get(worldName);
        WorldConfig world = VelocyxConfig.WORLDS.get(worldName);
        if (endpoint == null || world == null) {
            if (Bukkit.getWorld(worldName) == null) {
                VelocyxConfig.MESSAGES.UNKNOWN_WORLD.send(player, "{world}", worldName);
            } else {
                VelocyxConfig.MESSAGES.NO_WORLD.send(player, "{world}", worldName);
            }
            return true;
        }
        if (world.REQUIRE_PERMISSION && !(player.hasPermission("velocyx.rtp") && player.hasPermission("velocyx.rtp." + worldName))) {
            VelocyxConfig.MESSAGES.NO_PERMISSION.send(player);
            return true;
        }
        int remaining = cooldownRemaining(player, worldName, world.COOLDOWN_SECONDS);
        if (remaining > 0) {
            VelocyxConfig.MESSAGES.COOLDOWN.send(player, "{seconds}", Integer.toString(remaining));
            return true;
        }
        next(player, worldName, endpoint, SEARCH_TRIES);
        return true;
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
        if (args.length != 1) {
            return List.of();
        }
        String typed = args[0].toLowerCase(Locale.ROOT);
        List<String> worlds = new ArrayList<>();
        for (String worldName : Endpoints.all().keySet()) {
            WorldConfig world = VelocyxConfig.WORLDS.get(worldName);
            if (world == null || (world.REQUIRE_PERMISSION && !(sender.hasPermission("velocyx.rtp") && sender.hasPermission("velocyx.rtp." + worldName)))) {
                continue;
            }
            List<String> names = new ArrayList<>();
            for (String worldAlias : world.ALIASES) {
                if (Endpoints.resolve(worldAlias).equals(worldName)) {
                    names.add(worldAlias);
                }
            }
            if (names.isEmpty()) {
                names.add(worldName);
            }
            for (String name : names) {
                if (name.toLowerCase(Locale.ROOT).startsWith(typed)) {
                    worlds.add(name);
                }
            }
        }
        return worlds;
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

    private void next(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint, int tries) {
        SafeSpot queued = Endpoints.queues().poll(worldName);
        if (queued != null) {
            check(player, worldName, endpoint, queued, 0.0, tries);
        } else if (tries > 0) {
            search(player, worldName, endpoint, tries);
        } else {
            onPlayer(player, () -> VelocyxConfig.MESSAGES.NO_SPOT.send(player));
        }
    }

    private void search(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint, int tries) {
        Bukkit.getAsyncScheduler().runNow(Velocyx.instance(), scheduled -> {
            SearchResult result;
            long start = System.nanoTime();
            try {
                result = endpoint.search();
            } catch (Exception failure) {
                RTP current = Endpoints.all().get(worldName);
                if (current != null && current != endpoint) {
                    next(player, worldName, current, tries);
                    return;
                }
                Velocyx.LOGGER.error("Random teleport failed for {}", player.getName(), failure);
                onPlayer(player, () -> VelocyxConfig.MESSAGES.NO_SPOT.send(player));
                return;
            }
            SafeSpot spot = result.spot();
            if (spot == null) {
                onPlayer(player, () -> VelocyxConfig.MESSAGES.NO_SPOT.send(player));
                return;
            }
            check(player, worldName, endpoint, spot, (System.nanoTime() - start) / 1_000_000.0, tries - 1);
        });
    }

    private void check(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint, @NotNull SafeSpot spot, double millis, int tries) {
        if (!endpoint.area().contains(spot.x(), spot.z())) {
            next(player, worldName, endpoint, tries);
            return;
        }
        if (!VelocyxConfig.RECHECK_BEFORE_TELEPORT) {
            apply(player, worldName, endpoint, spot, millis);
            return;
        }
        Bukkit.getRegionScheduler().execute(Velocyx.instance(), endpoint.world(), spot.x() >> 4, spot.z() >> 4, () -> {
            if (endpoint.verify(spot)) {
                apply(player, worldName, endpoint, spot, millis);
            } else {
                next(player, worldName, endpoint, tries);
            }
        });
    }

    private void apply(@NotNull Player player, @NotNull String worldName, @NotNull RTP endpoint, @NotNull SafeSpot spot, double millis) {
        onPlayer(player, () -> {
            lastUse.put(player.getUniqueId() + ":" + worldName, System.currentTimeMillis());
            player.teleportAsync(new Location(endpoint.world(), spot.centerX(), spot.y(), spot.centerZ()), TeleportCause.PLUGIN).thenAccept(teleported -> {
                if (teleported) {
                    onPlayer(player, () -> VelocyxConfig.MESSAGES.TELEPORTED.send(player, "{x}", Integer.toString(spot.x()), "{y}", Integer.toString(spot.y()), "{z}", Integer.toString(spot.z()), "{ms}", String.format("%.2f", millis)));
                }
            });
        });
    }
}
