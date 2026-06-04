package net.vansencool.velocyx.region.inflate.impl;

import org.jetbrains.annotations.NotNull;

/**
 * Native binding placeholder for runtimes without the foreign function interface, replaced on Java 22 and above.
 */
public final class Libdeflate {
    public static final int RESULT_SUCCESS = 0;
    public static final int RESULT_INSUFFICIENT_SPACE = 3;

    private Libdeflate() {
    }

    /**
     * Allocates a native decompressor handle.
     */
    public static @NotNull Object allocDecompressor() {
        throw new UnsupportedOperationException("libdeflate requires Java 22 or above");
    }

    /**
     * Frees a native decompressor handle.
     */
    public static void freeDecompressor(@NotNull Object decompressor) {
        throw new UnsupportedOperationException("libdeflate requires Java 22 or above");
    }
}
