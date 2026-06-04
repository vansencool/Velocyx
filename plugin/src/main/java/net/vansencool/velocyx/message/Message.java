package net.vansencool.velocyx.message;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.vansencool.lsyaml.node.MapNode;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Configurable message with a destination type and optional sound.
 */
public final class Message {
    private final String text;
    private final MessageType type;
    private final @Nullable MessageSound sound;

    private Message(@NotNull String text, @NotNull MessageType type, @Nullable MessageSound sound) {
        this.text = text;
        this.type = type;
        this.sound = sound;
    }

    /**
     * Message parsed from a configuration block with a prefix prepended to chat text.
     */
    public static @NotNull Message from(@NotNull MapNode block, @NotNull String prefix) {
        String text = block.getString("text", "");
        MessageType type = type(block.getString("type", "chat"));
        return new Message(prefix + text, type, MessageSound.from(block.getMap("sound")));
    }

    /**
     * Plain chat message used when a configured message is absent.
     */
    public static @NotNull Message fallback(@NotNull String text) {
        return new Message(text, MessageType.CHAT, null);
    }

    private static void chat(@NotNull Player player, @NotNull String text) {
        player.sendRichMessage(text);
    }

    private static void actionBar(@NotNull Player player, @NotNull String text) {
        player.sendActionBar(MiniMessage.miniMessage().deserialize(text));
    }

    private static @NotNull String apply(@NotNull String text, @NotNull String @NotNull [] placeholders) {
        String resolved = text;
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            resolved = resolved.replace(placeholders[i], placeholders[i + 1]);
        }
        return resolved;
    }

    private static @NotNull MessageType type(@NotNull String name) {
        return switch (name.toLowerCase()) {
            case "actionbar" -> MessageType.ACTIONBAR;
            case "both" -> MessageType.BOTH;
            default -> MessageType.CHAT;
        };
    }

    /**
     * Sends the message to the player with the placeholder pairs applied.
     */
    public void send(@NotNull Player player, @NotNull String @NotNull ... placeholders) {
        String resolved = apply(text, placeholders);
        switch (type) {
            case CHAT -> chat(player, resolved);
            case ACTIONBAR -> actionBar(player, resolved);
            case BOTH -> {
                chat(player, resolved);
                actionBar(player, resolved);
            }
        }
        if (sound != null) {
            sound.play(player);
        }
    }
}
