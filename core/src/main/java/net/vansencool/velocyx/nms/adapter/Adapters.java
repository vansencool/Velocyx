package net.vansencool.velocyx.nms.adapter;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Registry that selects the adapter matching the running Minecraft version.
 */
public final class Adapters {
    /**
     * Oldest Minecraft version Velocyx has been tested on with Paper.
     */
    public static final MinecraftVersion OLDEST_TESTED = new MinecraftVersion(1, 21, 0);
    /**
     * Newest Minecraft version Velocyx has been tested on with Paper.
     */
    public static final MinecraftVersion NEWEST_TESTED = new MinecraftVersion(26, 4, 0);
    /**
     * Oldest Minecraft version Velocyx has been tested on with Folia.
     */
    public static final MinecraftVersion FOLIA_OLDEST_TESTED = new MinecraftVersion(1, 21, 4);
    /**
     * Newest Minecraft version Velocyx has been tested on with Folia.
     */
    public static final MinecraftVersion FOLIA_NEWEST_TESTED = new MinecraftVersion(26, 3, 0);
    private static final List<Entry> NEWEST_FIRST = List.of(
            new Entry(26, 3, 0, "net.vansencool.velocyx.nms.adapter.impl.V26_3Adapter"),
            new Entry(26, 1, 0, "net.vansencool.velocyx.nms.adapter.impl.V26_1Adapter"),
            new Entry(1, 21, 4, "net.vansencool.velocyx.nms.adapter.impl.V1_21_4Adapter"),
            new Entry(1, 21, 0, "net.vansencool.velocyx.nms.adapter.impl.V1_21Adapter")
    );
    private static NmsAdapter current;

    private Adapters() {
    }

    /**
     * Adapter of the running server, selected on first use.
     */
    public static synchronized @NotNull NmsAdapter current() {
        if (current == null) {
            current = select(MinecraftVersion.running());
        }
        return current;
    }

    private static @NotNull NmsAdapter select(@NotNull MinecraftVersion version) {
        for (Entry entry : NEWEST_FIRST) {
            if (version.atLeast(entry.major(), entry.minor(), entry.patch())) {
                return create(entry.className());
            }
        }
        throw new IllegalStateException("Unsupported Minecraft version " + version + ", Velocyx needs 1.21 or newer");
    }

    private static @NotNull NmsAdapter create(@NotNull String className) {
        try {
            return (NmsAdapter) Class.forName(className).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | LinkageError failure) {
            throw new IllegalStateException("Adapter " + className + " could not load on this server", failure);
        }
    }

    /**
     * Adapter class with the first version it supports.
     */
    private record Entry(int major, int minor, int patch, @NotNull String className) {
    }
}
