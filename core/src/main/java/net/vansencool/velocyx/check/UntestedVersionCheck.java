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
        boolean folia = folia();
        MinecraftVersion oldest = folia ? Adapters.FOLIA_OLDEST_TESTED : Adapters.OLDEST_TESTED;
        MinecraftVersion newest = folia ? Adapters.FOLIA_NEWEST_TESTED : Adapters.NEWEST_TESTED;
        if (running.atLeast(oldest) && !running.newerThan(newest)) {
            return;
        }
        Velocyx.LOGGER.warn("Velocyx has not been tested on {} {}, the tested versions are {} to {}.", folia ? "Folia" : "Paper", running, oldest, newest);
        Velocyx.LOGGER.warn("Running a demo search in every world to check that random teleport still works.");
        Bukkit.getAsyncScheduler().runNow(Velocyx.instance(), scheduled -> {
            for (Map.Entry<String, RTP> entry : endpoints.entrySet()) {
                search(entry.getKey(), entry.getValue());
            }
        });
    }

    private static boolean folia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        }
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
        Bukkit.getRegionScheduler().execute(Velocyx.instance(), endpoint.world(), spot.x() >> 4, spot.z() >> 4, () -> {
            try {
                boolean live = endpoint.verify(spot);
                Velocyx.LOGGER.info("Demo search in '{}' found {} after {} chunks, live recheck {}.", worldName, spot.describe(), result.scanned(), live ? "passed" : "failed");
            } catch (Exception failure) {
                Velocyx.LOGGER.error("Demo search in '{}' found {}, but the live recheck failed, turn off recheck-before-teleport until Velocyx is updated.", worldName, spot.describe(), failure);
            }
        });
    }
}
