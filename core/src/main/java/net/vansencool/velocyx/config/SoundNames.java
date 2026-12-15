package net.vansencool.velocyx.config;

import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolver of configured sound names to sound keys, accepting Bukkit names and namespaced keys.
 */
public final class SoundNames {
    private static volatile @Nullable Map<String, String> bukkitNames;

    private SoundNames() {
    }

    /**
     * Sound key for the configured name, or null when blank or unknown.
     */
    public static @Nullable String key(@NotNull String configured) {
        String name = configured.trim();
        if (name.isEmpty()) {
            return null;
        }
        if (name.indexOf(':') >= 0 || name.indexOf('.') >= 0) {
            return name.toLowerCase(Locale.ROOT);
        }
        return bukkitNames().get(name.toUpperCase(Locale.ROOT));
    }

    private static @NotNull Map<String, String> bukkitNames() {
        Map<String, String> names = bukkitNames;
        if (names != null) {
            return names;
        }
        Map<String, String> built = new HashMap<>();
        for (Keyed sound : Registry.SOUNDS) {
            NamespacedKey key = sound.getKey();
            built.put(key.getKey().replace('.', '_').toUpperCase(Locale.ROOT), key.toString());
        }
        bukkitNames = built;
        return built;
    }
}
