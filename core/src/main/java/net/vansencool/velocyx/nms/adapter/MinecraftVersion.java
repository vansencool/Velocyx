package net.vansencool.velocyx.nms.adapter;

import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

/**
 * Minecraft release number split into its numeric parts.
 */
public record MinecraftVersion(int major, int minor, int patch) {

    /**
     * Version of the running server.
     */
    public static @NotNull MinecraftVersion running() {
        return parse(Bukkit.getMinecraftVersion());
    }

    /**
     * Parses a release string such as 1.21.11 or 26.3, ignoring any suffix after the digits.
     */
    public static @NotNull MinecraftVersion parse(@NotNull String text) {
        String[] parts = text.split("\\.");
        return new MinecraftVersion(leadingNumber(parts, 0), leadingNumber(parts, 1), leadingNumber(parts, 2));
    }

    private static int leadingNumber(@NotNull String @NotNull [] parts, int index) {
        if (index >= parts.length) {
            return 0;
        }
        String part = parts[index];
        int end = 0;
        while (end < part.length() && Character.isDigit(part.charAt(end))) {
            end++;
        }
        return end == 0 ? 0 : Integer.parseInt(part.substring(0, end));
    }

    /**
     * Whether this version is the given version or newer.
     */
    public boolean atLeast(@NotNull MinecraftVersion other) {
        return atLeast(other.major, other.minor, other.patch);
    }

    /**
     * Whether this version is newer than the given version.
     */
    public boolean newerThan(@NotNull MinecraftVersion other) {
        return atLeast(other.major, other.minor, other.patch + 1);
    }

    /**
     * Whether this version is the given release or newer.
     */
    public boolean atLeast(int otherMajor, int otherMinor, int otherPatch) {
        if (major != otherMajor) {
            return major > otherMajor;
        }
        if (minor != otherMinor) {
            return minor > otherMinor;
        }
        return patch >= otherPatch;
    }

    @Override
    public @NotNull String toString() {
        return major + "." + minor + (patch == 0 ? "" : "." + patch);
    }
}
