package net.vansencool.velocyx.message;

import net.vansencool.lsyaml.node.MapNode;
import net.vansencool.velocyx.Velocyx;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * Named messages resolved from the configuration messages section.
 */
public final class Messages {
    private final Map<String, Message> byName = new HashMap<>();

    private Messages(@NotNull Map<String, Message> byName) {
        this.byName.putAll(byName);
    }

    /**
     * Messages parsed from the configuration section, prefixing each with the configured prefix.
     */
    public static @NotNull Messages from(@NotNull MapNode section) {
        String prefix = section.getString("prefix", "");
        Map<String, Message> byName = new HashMap<>();
        for (String key : section.keys()) {
            if (key.equals("prefix")) {
                continue;
            }
            MapNode block = section.getMap(key);
            if (block == null) {
                Velocyx.LOGGER.warn("Message '{}' is not a block with text and type, ignoring it.", key);
                continue;
            }
            byName.put(key, Message.from(block, prefix));
        }
        return new Messages(byName);
    }

    /**
     * Message registered under the name, or a logged plain fallback when missing.
     */
    public @NotNull Message get(@NotNull String name) {
        Message message = byName.get(name);
        if (message == null) {
            Velocyx.LOGGER.warn("Missing message '{}' in config.yml, using a plain fallback.", name);
            Message fallback = Message.fallback(name);
            byName.put(name, fallback);
            return fallback;
        }
        return message;
    }
}
