package net.vansencool.velocyx.endpoint;

import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.api.rtp.RTP;
import net.vansencool.velocyx.config.VelocyxConfig;
import net.vansencool.velocyx.config.VelocyxConfig.WorldConfig;
import net.vansencool.velocyx.queue.QueueManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Live random teleport endpoints and spot queues of every configured world.
 */
public final class Endpoints {
    private static volatile Map<String, RTP> all = Map.of();
    private static volatile Map<String, String> aliases = Map.of();
    private static volatile @Nullable QueueManager queues;

    private Endpoints() {
    }

    /**
     * Endpoints per world name.
     */
    public static @NotNull Map<String, RTP> all() {
        return all;
    }

    /**
     * World name the typed name or alias refers to, or the typed name when it matches none.
     */
    public static @NotNull String resolve(@NotNull String typed) {
        if (all.containsKey(typed)) {
            return typed;
        }
        return aliases.getOrDefault(typed.toLowerCase(Locale.ROOT), typed);
    }

    /**
     * Spot queues of the current endpoints.
     */
    public static @NotNull QueueManager queues() {
        return Objects.requireNonNull(queues, "Velocyx is not enabled");
    }

    /**
     * Builds endpoints and queues from the config, then closes the previous ones.
     */
    public static synchronized void rebuild() {
        Map<String, RTP> built = new LinkedHashMap<>();
        try {
            for (Map.Entry<String, WorldConfig> entry : VelocyxConfig.WORLDS.entrySet()) {
                RTP endpoint = EndpointFactory.create(entry.getKey(), entry.getValue());
                if (endpoint != null) {
                    built.put(entry.getKey(), endpoint);
                }
            }
        } catch (RuntimeException failure) {
            built.values().forEach(RTP::close);
            throw failure;
        }
        Map<String, String> names = new HashMap<>();
        for (String worldName : built.keySet()) {
            for (String alias : VelocyxConfig.WORLDS.get(worldName).ALIASES) {
                String key = alias.toLowerCase(Locale.ROOT);
                String taken = built.containsKey(alias) ? alias : names.get(key);
                if (taken != null) {
                    Velocyx.LOGGER.warn("Alias '{}' of world '{}' is already used by world '{}', ignoring it.", alias, worldName, taken);
                    continue;
                }
                names.put(key, worldName);
            }
        }
        Map<String, RTP> previous = all;
        QueueManager previousQueues = queues;
        all = Collections.unmodifiableMap(built);
        aliases = Collections.unmodifiableMap(names);
        queues = new QueueManager(all);
        if (previousQueues != null) {
            previousQueues.close();
        }
        previous.values().forEach(RTP::close);
    }

    /**
     * Closes every endpoint and queue.
     */
    public static synchronized void close() {
        QueueManager current = queues;
        if (current != null) {
            current.close();
        }
        all.values().forEach(RTP::close);
        all = Map.of();
        aliases = Map.of();
        queues = null;
    }
}
