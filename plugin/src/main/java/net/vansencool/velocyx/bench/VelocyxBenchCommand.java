package net.vansencool.velocyx.bench;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.bench.mode.BenchMode;
import net.vansencool.velocyx.bench.result.BenchResult;
import net.vansencool.velocyx.rtp.RTP;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * Command running timed benchmarks of the random teleport endpoints.
 */
public final class VelocyxBenchCommand extends Command {
    public VelocyxBenchCommand() {
        super("velocyxbench", "Benchmark random teleport endpoints.", "/velocyxbench <world|all> [warmupSeconds] [runSeconds] [random|predictable|both]", List.of());
    }

    private static long seconds(@NotNull String @NotNull [] args, int index, int fallback) {
        if (args.length <= index) {
            return fallback * 1_000_000_000L;
        }
        try {
            return Long.parseLong(args[index]) * 1_000_000_000L;
        } catch (NumberFormatException ignored) {
            return fallback * 1_000_000_000L;
        }
    }

    private static @NotNull BenchMode mode(@NotNull String name) {
        return switch (name.toLowerCase()) {
            case "random" -> BenchMode.RANDOM;
            case "predictable" -> BenchMode.PREDICTABLE;
            default -> BenchMode.BOTH;
        };
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("players only");
            return true;
        }
        if (args.length < 1) {
            player.sendRichMessage("usage: " + getUsage());
            return true;
        }
        String target = args[0];
        long warmupNanos = seconds(args, 1, 5);
        long runNanos = seconds(args, 2, 30);
        BenchMode mode = mode(args.length > 3 ? args[3] : "both");
        Velocyx velocyx = Velocyx.instance();
        velocyx.getServer().getScheduler().runTaskAsynchronously(velocyx, () -> benchmark(player, target, warmupNanos, runNanos, mode));
        return true;
    }

    private void benchmark(@NotNull Player player, @NotNull String target, long warmupNanos, long runNanos, @NotNull BenchMode mode) {
        for (Map.Entry<String, RTP> entry : Velocyx.endpoints().entrySet()) {
            if (!target.equalsIgnoreCase("all") && !target.equalsIgnoreCase(entry.getKey())) {
                continue;
            }
            Velocyx.messages().get("bench-header").send(player, "{world}", entry.getKey());
            if (mode != BenchMode.PREDICTABLE) {
                report(player, "random", entry.getValue(), false, warmupNanos, runNanos);
            }
            if (mode != BenchMode.RANDOM) {
                report(player, "predictable", entry.getValue(), true, warmupNanos, runNanos);
            }
        }
    }

    private void report(@NotNull Player player, @NotNull String label, @NotNull RTP endpoint, boolean ordered, long warmupNanos, long runNanos) {
        try {
            Benchmark benchmark = new Benchmark(endpoint, ordered, warmupNanos, runNanos);
            BenchResult result = benchmark.run();
            Velocyx.messages().get("bench-result").send(player, "{label}", label, "{searches}", String.format("%.0f", result.searchesPerSecond()), "{ms}", String.format("%.3f", result.millisPerSearch()), "{chunks-search}", String.format("%.1f", result.chunksPerSearch()), "{chunks-s}", String.format("%.0f", result.chunksPerSecond()), "{hit}", String.format("%.0f", result.hitRate() * 100.0), "{state}", Long.toString(benchmark.blackholeState()));
        } catch (Exception failure) {
            player.sendRichMessage(label + " failed: " + failure);
            Velocyx.LOGGER.error("benchmark failed", failure);
        }
    }
}
