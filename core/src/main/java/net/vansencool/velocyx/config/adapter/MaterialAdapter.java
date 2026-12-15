package net.vansencool.velocyx.config.adapter;

import net.vansencool.lsyaml.binding.ConfigAdapter;
import net.vansencool.lsyaml.node.ScalarNode;
import net.vansencool.lsyaml.node.YamlNode;
import net.vansencool.velocyx.Velocyx;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Config adapter for a block material written by name.
 */
public final class MaterialAdapter implements ConfigAdapter<Material> {

    @Override
    public @Nullable Material fromNode(@NotNull YamlNode node) {
        String raw = node instanceof ScalarNode scalar ? scalar.getStringValue() : null;
        Material material = raw == null ? null : Material.matchMaterial(raw);
        if (material == null || !material.isBlock()) {
            Velocyx.LOGGER.warn("Unknown block '{}', skipping it.", raw);
            return null;
        }
        return material;
    }

    @Override
    public @NotNull YamlNode toNode(@NotNull Material value) {
        return new ScalarNode(value.name());
    }
}
