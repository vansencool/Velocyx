package net.vansencool.velocyx.region.inflate.impl;

import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Native libdeflate zlib decompressor bound through the foreign function interface.
 */
public final class Libdeflate {
    public static final int RESULT_SUCCESS = 0;
    public static final int RESULT_INSUFFICIENT_SPACE = 3;
    private static final MethodHandle ALLOC_DECOMPRESSOR;
    private static final MethodHandle FREE_DECOMPRESSOR;
    private static final MethodHandle ZLIB_DECOMPRESS_EX;
    private static final Arena GLOBAL_ARENA = Arena.ofShared();

    static {
        Path soPath = extractNativeLibrary();
        System.load(soPath.toAbsolutePath().toString());
        SymbolLookup lookup = SymbolLookup.libraryLookup(soPath, GLOBAL_ARENA);
        Linker linker = Linker.nativeLinker();
        ALLOC_DECOMPRESSOR = linker.downcallHandle(lookup.find("libdeflate_alloc_decompressor").orElseThrow(), FunctionDescriptor.of(ValueLayout.ADDRESS));
        FREE_DECOMPRESSOR = linker.downcallHandle(lookup.find("libdeflate_free_decompressor").orElseThrow(), FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        ZLIB_DECOMPRESS_EX = linker.downcallHandle(lookup.find("libdeflate_zlib_decompress_ex").orElseThrow(), FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    }

    private Libdeflate() {
    }

    /**
     * Allocates a native decompressor handle.
     */
    public static @NotNull MemorySegment allocDecompressor() {
        try {
            return (MemorySegment) ALLOC_DECOMPRESSOR.invoke();
        } catch (Throwable failure) {
            throw new RuntimeException(failure);
        }
    }

    /**
     * Frees a native decompressor handle.
     */
    public static void freeDecompressor(@NotNull MemorySegment decompressor) {
        try {
            FREE_DECOMPRESSOR.invoke(decompressor);
        } catch (Throwable failure) {
            throw new RuntimeException(failure);
        }
    }

    /**
     * Inflates a zlib stream returning the libdeflate result code.
     */
    public static int zlibDecompressEx(@NotNull MemorySegment decompressor, @NotNull MemorySegment in, long inSize, @NotNull MemorySegment out, long outSize, @NotNull MemorySegment actualInOut, @NotNull MemorySegment actualOutOut) {
        try {
            return (int) ZLIB_DECOMPRESS_EX.invoke(decompressor, in, inSize, out, outSize, actualInOut, actualOutOut);
        } catch (Throwable failure) {
            throw new RuntimeException(failure);
        }
    }

    private static @NotNull Path extractNativeLibrary() {
        try (InputStream in = Libdeflate.class.getResourceAsStream("/linux_x86_64/velocity-compress.so")) {
            return in != null ? copyToTemp(in) : locateInServerLibraries();
        } catch (Exception failure) {
            throw new RuntimeException("failed to extract velocity-compress.so", failure);
        }
    }

    private static @NotNull Path locateInServerLibraries() throws Exception {
        Path serverLib = Path.of(System.getProperty("user.dir"), "libraries", "com", "velocitypowered", "velocity-native");
        if (!Files.isDirectory(serverLib)) {
            throw new RuntimeException("velocity-native dir not found at " + serverLib);
        }
        Path jar = Files.list(serverLib).flatMap(Libdeflate::listQuietly).filter(p -> p.getFileName().toString().endsWith(".jar")).findFirst().orElseThrow(() -> new RuntimeException("no velocity-native jar under " + serverLib));
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry("linux_x86_64/velocity-compress.so");
            if (entry == null) {
                throw new RuntimeException("velocity-compress.so not in jar " + jar);
            }
            try (InputStream in = zip.getInputStream(entry)) {
                return copyToTemp(in);
            }
        }
    }

    private static @NotNull Stream<Path> listQuietly(@NotNull Path directory) {
        try {
            return Files.list(directory);
        } catch (Exception failure) {
            return Stream.empty();
        }
    }

    private static @NotNull Path copyToTemp(@NotNull InputStream in) throws Exception {
        Path temp = Files.createTempFile("velocyx-libdeflate-", ".so");
        temp.toFile().deleteOnExit();
        Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
        return temp;
    }
}
