package net.vansencool.velocyx.message;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.vansencool.lsyaml.node.MapNode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sound played alongside a message, resolved from a configuration block.
 */
public final class MessageSound {
    private final Sound sound;

    private MessageSound(@NotNull Sound sound) {
        this.sound = sound;
    }

    /**
     * Sound parsed from a configuration block, or null when absent.
     */
    public static @Nullable MessageSound from(@Nullable MapNode block) {
        if (block == null) {
            return null;
        }
        String raw = block.getString("sound");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        float volume = (float) block.getDouble("volume", 1.0);
        float pitch = (float) block.getDouble("pitch", 1.0);
        return new MessageSound(Sound.sound(Key.key(raw.trim().toLowerCase()), Sound.Source.MASTER, volume, pitch));
    }

    /**
     * Plays the sound to the player.
     */
    public void play(@NotNull Player player) {
        player.playSound(sound);
    }
}
