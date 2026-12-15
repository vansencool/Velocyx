package net.vansencool.velocyx.config.adapter;

import net.vansencool.lsyaml.binding.ConfigAdapter;
import net.vansencool.lsyaml.node.ScalarNode;
import net.vansencool.lsyaml.node.YamlNode;
import net.vansencool.velocyx.Velocyx;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;

/**
 * Config adapter for an enum written as its lowercase constant name.
 */
public final class EnumAdapter<E extends Enum<E>> implements ConfigAdapter<E> {
    private final Class<E> type;

    public EnumAdapter(@NotNull Class<E> type) {
        this.type = type;
    }

    @Override
    public @Nullable E fromNode(@NotNull YamlNode node) {
        String raw = node instanceof ScalarNode scalar ? scalar.getStringValue() : null;
        if (raw != null) {
            for (E constant : type.getEnumConstants()) {
                if (constant.name().equalsIgnoreCase(raw.trim())) {
                    return constant;
                }
            }
        }
        Velocyx.LOGGER.warn("Unknown {} value '{}', expected one of {}, using the default.", type.getSimpleName(), raw, Arrays.toString(type.getEnumConstants()).toLowerCase(Locale.ROOT));
        return null;
    }

    @Override
    public @NotNull YamlNode toNode(@NotNull E value) {
        return new ScalarNode(value.name().toLowerCase(Locale.ROOT));
    }
}
