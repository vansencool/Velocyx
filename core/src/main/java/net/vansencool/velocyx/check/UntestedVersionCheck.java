package net.vansencool.velocyx.check;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.api.rtp.SearchResult;
import net.vansencool.velocyx.api.spot.SafeSpot;
import net.vansencool.velocyx.nms.adapter.Adapters;
import net.vansencool.velocyx.nms.adapter.MinecraftVersion;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Demo search run once on Minecraft versions newer than the newest tested one.
 */
public final class UntestedVersionCheck {

    private UntestedVersionCheck() {
    }

    /**
     * Runs a demo search on every endpoint when the server is newer than the newest tested version.
     */
    public static void run(@NotNull Map<String, RTP> endpoints) {
        MinecraftVersion running = MinecraftVersion.running();
        MinecraftVersion tested = Adapters.NEWEST_TESTED;
        if (!running.atLeast(tested.major(), tested.minor(), tested.patch() + 1)) {
            return;
        }
        Velocyx.LOGGER.warn("Velocyx has not been tested on Minecraft {}, the newest tested version is {}.", Bukkit.getMinecraftVersion(), tested.major() + "." + tested.minor() + (tested.patch() == 0 ? "" : "." + tested.patch()));
        Velocyx.LOGGER.warn("Running a demo search in every world to check that random teleport still works.");
        Velocyx velocyx = Velocyx.instance();
        Bukkit.getScheduler().runTaskAsynchronously(velocyx, () -> {
            for (Map.Entry<String, RTP> entry : endpoints.entrySet()) {
                search(entry.getKey(), entry.getValue());
            }
        });
    }

    private static void search(@NotNull String worldName, @NotNull RTP endpoint) {
        SearchResult result;
        try {
            result = endpoint.search();
        } catch (Exception failure) {
            Velocyx.LOGGER.error("Demo search in '{}' failed, random teleport is broken on this version.", worldName, failure);
            return;
        }
        SafeSpot spot = result.spot();
        if (spot == null) {
            if (result.scanned() > 0 && result.rejected() == result.scanned()) {
                Velocyx.LOGGER.error("Demo search in '{}' could not read any of {} chunks, the chunk format has probably changed on this version.", worldName, result.scanned());
            } else {
                Velocyx.LOGGER.warn("Demo search in '{}' found no spot after {} chunks. If this world has generated terrain, random teleport may be broken on this version.", worldName, result.scanned());
            }
            return;
        }
        Velocyx velocyx = Velocyx.instance();
        Bukkit.getScheduler().runTask(velocyx, () -> {
            try {
                boolean live = endpoint.verify(spot);
                Velocyx.LOGGER.info("Demo search in '{}' found {} after {} chunks, live recheck {}.", worldName, spot.describe(), result.scanned(), live ? "passed" : "failed");
            } catch (Exception failure) {
                Velocyx.LOGGER.error("Demo search in '{}' found {}, but the live recheck failed, turn off recheck-before-teleport until Velocyx is updated.", worldName, spot.describe(), failure);
            }
        });
    }
}
