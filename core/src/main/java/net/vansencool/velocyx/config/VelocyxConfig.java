package net.vansencool.velocyx.config;

import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.vansencool.lsyaml.binding.ConfigLoader;
import net.vansencool.lsyaml.binding.PreferKeysWith;
import net.vansencool.velocyx.Velocyx;
import net.vansencool.velocyx.config.adapter.EnumAdapter;
import net.vansencool.velocyx.config.adapter.MaterialAdapter;
import net.vansencool.velocyx.message.MessageType;
import net.vansencool.velocyx.queue.RefillMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Velocyx configuration bound from config.yml.
 */
@PreferKeysWith("-")
public final class VelocyxConfig {
    public static int THREADS = 4;
    public static boolean RECHECK_BEFORE_TELEPORT = true;

    public static Queue QUEUE = new Queue();
    public static Messages MESSAGES = new Messages();
    public static Map<String, WorldConfig> WORLDS = new LinkedHashMap<>();

    private VelocyxConfig() {
    }

    /**
     * Loads config.yml from the plugin data folder, merged with the bundled file.
     */
    public static void load(@NotNull JavaPlugin plugin) {
        ConfigLoader.registerAdapter(MessageType.class, new EnumAdapter<>(MessageType.class));
        ConfigLoader.registerAdapter(RefillMode.class, new EnumAdapter<>(RefillMode.class));
        ConfigLoader.registerAdapter(Material.class, new MaterialAdapter());
        InputStream bundled = Objects.requireNonNull(plugin.getResource("config.yml"), "bundled config.yml");
        ConfigLoader.setLatestConfig(VelocyxConfig.class, bundled);
        Path folder = plugin.getDataFolder().toPath();
        try {
            Files.createDirectories(folder);
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not create the plugin data folder " + folder, failure);
        }
        ConfigLoader.load(VelocyxConfig.class, folder.resolve("config.yml"));
    }

    /**
     * Precomputed spot queue section.
     */
    public static final class Queue {
        public boolean ENABLED = false;
        public int SIZE = 10;

        public Refill REFILL = new Refill();

        /**
         * Queue refill section.
         */
        public static final class Refill {
            public RefillMode MODE = RefillMode.THRESHOLD;
            public int AT_OR_BELOW = 4;
            public int AFTER_TELEPORTS = 2;
        }
    }

    /**
     * Messages section.
     */
    public static final class Messages {
        public String PREFIX = "<#d95cff>Velocyx <#c9a9dd>";
        public Message TELEPORTED = new Message("teleported you to <#d95cff>{x} {y} {z}</#d95cff> in <#d95cff>{ms}ms", MessageType.BOTH);
        public Message NO_SPOT = new Message("found no safe spot, try again", MessageType.CHAT);
        public Message COOLDOWN = new Message("wait <#d95cff>{seconds}s</#d95cff> before teleporting again", MessageType.ACTIONBAR);
        public Message NO_PERMISSION = new Message("you may not use that", MessageType.CHAT);
        public Message NO_WORLD = new Message("random teleport is not set up for this world", MessageType.CHAT);

        /**
         * Configured message with a destination and optional sound.
         */
        public static final class Message {
            public String TEXT = "";
            public MessageType TYPE = MessageType.CHAT;

            public @Nullable SoundEffect SOUND = null;

            @SuppressWarnings("unused")
            public Message() {
            }

            public Message(@NotNull String text, @NotNull MessageType type) {
                this.TEXT = text;
                this.TYPE = type;
            }

            /**
             * Sends the prefixed message to the player with the placeholder pairs applied.
             */
            public void send(@NotNull Player player, @NotNull String @NotNull ... placeholders) {
                String resolved = MESSAGES.PREFIX + TEXT;
                for (int i = 0; i + 1 < placeholders.length; i += 2) {
                    resolved = resolved.replace(placeholders[i], placeholders[i + 1]);
                }
                if (TYPE != MessageType.ACTIONBAR) {
                    player.sendRichMessage(resolved);
                }
                if (TYPE != MessageType.CHAT) {
                    player.sendActionBar(MiniMessage.miniMessage().deserialize(resolved));
                }
                if (SOUND != null) {
                    SOUND.play(player);
                }
            }

            /**
             * Sound played alongside a message.
             */
            public static final class SoundEffect {
                public String SOUND = "";
                public double VOLUME = 1.0;
                public double PITCH = 1.0;

                /**
                 * Plays the sound to the player, warning when the sound is unknown.
                 */
                @SuppressWarnings("PatternValidation")
                public void play(@NotNull Player player) {
                    String key = SoundNames.key(SOUND);
                    if (key == null) {
                        Velocyx.LOGGER.warn("Unknown sound '{}', playing no sound.", SOUND);
                        return;
                    }
                    try {
                        player.playSound(Sound.sound(Key.key(key), Sound.Source.MASTER, (float) VOLUME, (float) PITCH));
                    } catch (InvalidKeyException invalid) {
                        Velocyx.LOGGER.warn("Invalid sound '{}', playing no sound.", SOUND);
                    }
                }
            }
        }
    }

    /**
     * Random teleport rules of one world.
     */
    public static final class WorldConfig {
        public boolean ENABLED = true;
        public boolean REQUIRE_PERMISSION = false;
        public int COOLDOWN_SECONDS = 5;
        public int CENTER_X = 0;
        public int CENTER_Z = 0;
        public int MIN_RADIUS = 0;
        public int MAX_RADIUS = 0;
        public boolean HONOR_WORLD_BORDER = true;
        public int ATTEMPTS = 4096;
        public @Nullable Integer MIN_Y = null;
        public @Nullable Integer MAX_Y = null;
        public int HEADROOM = 2;
        public int SAMPLE_STEP = 4;
        public List<Material> REQUIRED_BELOW = new ArrayList<>();
        public Map<Material, Integer> BANNED = new LinkedHashMap<>();

        public OpenArea OPEN_AREA = new OpenArea();
        public FlatArea FLAT_AREA = new FlatArea();

        /**
         * Clear space required around a landing spot.
         */
        public static final class OpenArea {
            public int SIZE = 0;
            public int HEIGHT = 2;
        }

        /**
         * Ground flatness required around a landing spot.
         */
        public static final class FlatArea {
            public int SIZE = 0;
            public int MAX_DROP = 0;
        }
    }
}
