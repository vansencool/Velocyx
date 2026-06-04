package net.vansencool.velocyx.bench.compare;

import net.vansencool.velocyx.Velocyx;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Command measuring the load and column check rate of the chunk API approach used by BetterRTP at https://github.com/RonanPlugins/BetterRTP/blob/master/src/main/java/me/SuperRonanCraft/BetterRTP/references/rtpinfo/RandomLocation.java.
 */
public final class ChunkLoadBenchCommand extends Command {
    public ChunkLoadBenchCommand() {
        super("velocyxloadbench", "Benchmark the load and check rate of the chunk API.", "/velocyxloadbench [attempts] [radius]", List.of());
    }

    private static int positive(@NotNull String @NotNull [] args, int index, int fallback) {
        if (args.length <= index) {
            return fallback;
        }
        try {
            return Math.max(1, Integer.parseInt(args[index]));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("players only");
            return true;
        }
        int attempts = positive(args, 0, 1000);
        int radius = positive(args, 1, 1500);
        attempt(player, player.getWorld(), attempts, radius, new AtomicInteger(), new AtomicInteger(), System.nanoTime());
        return true;
    }

    private void attempt(@NotNull Player player, @NotNull World world, int attempts, int radius, @NotNull AtomicInteger done, @NotNull AtomicInteger hits, long start) {
        if (done.get() >= attempts) {
            long nanos = System.nanoTime() - start;
            long perSecond = attempts * 1_000_000_000L / nanos;
            player.sendRichMessage("<#d95cff>" + attempts + " attempts</#d95cff> in <#d95cff>" + nanos / 1_000_000L + "ms</#d95cff> · <#d95cff>" + perSecond + "/s</#d95cff> · " + hits.get() + " hits");
            return;
        }
        int x = ThreadLocalRandom.current().nextInt(-radius, radius);
        int z = ThreadLocalRandom.current().nextInt(-radius, radius);
        world.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk -> {
            if (check(world, x, z) != null) {
                hits.incrementAndGet();
            }
            world.removePluginChunkTicket(x >> 4, z >> 4, Velocyx.instance());
            done.incrementAndGet();
            attempt(player, world, attempts, radius, done, hits, start);
        });
    }

    private @Nullable Block check(@NotNull World world, int x, int z) {
        Block floor = world.getHighestBlockAt(x, z);
        if (floor.getType().toString().endsWith("AIR")) {
            floor = world.getBlockAt(x, floor.getY() - 1, z);
        }
        if (!floor.getType().isSolid()) {
            return null;
        }
        Material above = world.getBlockAt(x, floor.getY() + 1, z).getType();
        return above == Material.AIR ? floor : null;
    }
}
