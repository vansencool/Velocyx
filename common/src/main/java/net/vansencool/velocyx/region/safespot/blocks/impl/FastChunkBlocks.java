package net.vansencool.velocyx.region.safespot.blocks.impl;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.vansencool.velocyx.region.nbt.NbtReader;
import net.vansencool.velocyx.region.safespot.blocks.BlockSource;
import org.bukkit.Material;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Block states of one chunk decoded by a hand rolled NBT parser and manual palette unpacking.
 */
public final class FastChunkBlocks implements BlockSource {
    private static final byte[] NAME_SECTIONS = NbtReader.nameBytes("sections");
    private static final byte[] NAME_Y = NbtReader.nameBytes("Y");
    private static final byte[] NAME_BLOCK_STATES = NbtReader.nameBytes("block_states");
    private static final byte[] NAME_PALETTE = NbtReader.nameBytes("palette");
    private static final byte[] NAME_DATA = NbtReader.nameBytes("data");
    private static final byte[] NAME_BLOCK_NAME = NbtReader.nameBytes("Name");
    private static final byte[] NAME_BLOCK_ID = NbtReader.nameBytes("id");
    private static final byte[] NAME_WRAPPED = NbtReader.nameBytes("");
    private static final byte[][] NAME_KEYS = {NAME_BLOCK_NAME, NAME_BLOCK_ID, NAME_WRAPPED};
    private static final byte[] NAME_STATUS = NbtReader.nameBytes("Status");
    private static final byte[] NAME_STATUS_LOWER = NbtReader.nameBytes("status");
    private static final String STATUS_FULL = "minecraft:full";
    private static final byte[] NAME_HEIGHTMAPS = NbtReader.nameBytes("Heightmaps");
    private static final byte[] NAME_MOTION_BLOCKING = NbtReader.nameBytes("MOTION_BLOCKING");
    private static final Map<String, BlockState> STATE_CACHE = new ConcurrentHashMap<>();
    private final int minSectionY;
    private final int minY;
    private final int heightBits;
    private final int heightValuesPerLong;
    private final BlockState[][] sectionStates;
    private final long[][] sectionData;
    private final int[] sectionBits;
    private int highestSection = Integer.MIN_VALUE;
    private long @Nullable [] motionBlocking;

    private FastChunkBlocks(int minSectionY, int span) {
        this.minSectionY = minSectionY;
        this.minY = minSectionY << 4;
        this.heightBits = 32 - Integer.numberOfLeadingZeros(span * 16);
        this.heightValuesPerLong = 64 / heightBits;
        this.sectionStates = new BlockState[span][];
        this.sectionData = new long[span][];
        this.sectionBits = new int[span];
    }

    /**
     * Decodes chunk NBT bytes into sections, or null when the chunk is not fully generated or has no sections.
     */
    public static @Nullable FastChunkBlocks decode(byte @NotNull [] nbt, int minSectionY, int maxSectionY) throws IOException {
        NbtReader reader = new NbtReader();
        reader.wrap(nbt, 0);
        if (reader.readByte() != NbtReader.TAG_COMPOUND) {
            throw new IOException("expected root compound");
        }
        reader.skipString();
        FastChunkBlocks blocks = new FastChunkBlocks(minSectionY, maxSectionY - minSectionY + 1);
        return blocks.readRoot(reader) ? blocks : null;
    }

    private static @NotNull BlockState resolve(@NotNull String name) {
        return STATE_CACHE.computeIfAbsent(name, FastChunkBlocks::lookup);
    }

    private static @NotNull BlockState lookup(@NotNull String name) {
        Material material = Material.matchMaterial(name);
        return material == null || !material.isBlock() ? Blocks.AIR.defaultBlockState() : CraftMagicNumbers.getBlock(material).defaultBlockState();
    }

    private static boolean nameKey(@NotNull NbtReader reader) {
        for (byte[] key : NAME_KEYS) {
            if (reader.nameAtCursorEquals(key)) {
                reader.skipBytes(2 + key.length);
                return true;
            }
        }
        return false;
    }

    /**
     * Topmost motion blocking Y at the in chunk column from the heightmap, or minimum when absent.
     */
    public int surfaceY(int localX, int localZ) {
        if (motionBlocking == null) {
            return Integer.MIN_VALUE;
        }
        int index = localX + (localZ << 4);
        int value = (int) ((motionBlocking[index / heightValuesPerLong] >> (index % heightValuesPerLong * heightBits)) & ((1L << heightBits) - 1));
        return minY + value - 1;
    }

    /**
     * Highest Y worth scanning, above which every section is absent.
     */
    public int highestY() {
        return highestSection == Integer.MIN_VALUE ? minSectionY << 4 : ((minSectionY + highestSection) << 4) + 15;
    }

    private boolean readRoot(@NotNull NbtReader reader) throws IOException {
        boolean any = false;
        boolean full = false;
        while (true) {
            byte tag = reader.readByte();
            if (tag == NbtReader.TAG_END) {
                return any && full;
            }
            if (tag == NbtReader.TAG_STRING && (reader.nameAtCursorEquals(NAME_STATUS) || reader.nameAtCursorEquals(NAME_STATUS_LOWER))) {
                reader.skipBytes(2 + NAME_STATUS.length);
                full = STATUS_FULL.equals(reader.readStringAlloc());
                if (!full) {
                    return false;
                }
            } else if (tag == NbtReader.TAG_LIST && reader.nameAtCursorEquals(NAME_SECTIONS)) {
                reader.skipBytes(2 + NAME_SECTIONS.length);
                any = readSections(reader);
            } else if (tag == NbtReader.TAG_COMPOUND && reader.nameAtCursorEquals(NAME_HEIGHTMAPS)) {
                reader.skipBytes(2 + NAME_HEIGHTMAPS.length);
                readHeightmaps(reader);
            } else {
                reader.skipString();
                reader.skipPayload(tag);
            }
        }
    }

    private void readHeightmaps(@NotNull NbtReader reader) throws IOException {
        while (true) {
            byte tag = reader.readByte();
            if (tag == NbtReader.TAG_END) {
                return;
            }
            if (tag == NbtReader.TAG_LONG_ARRAY && reader.nameAtCursorEquals(NAME_MOTION_BLOCKING)) {
                reader.skipBytes(2 + NAME_MOTION_BLOCKING.length);
                this.motionBlocking = reader.readLongArray(reader.readInt());
            } else {
                reader.skipString();
                reader.skipPayload(tag);
            }
        }
    }

    private boolean readSections(@NotNull NbtReader reader) throws IOException {
        byte elementType = reader.readByte();
        int count = reader.readInt();
        if (count <= 0 || elementType != NbtReader.TAG_COMPOUND) {
            return false;
        }
        boolean any = false;
        for (int i = 0; i < count; i++) {
            any |= readSection(reader);
        }
        return any;
    }

    private boolean readSection(@NotNull NbtReader reader) throws IOException {
        int y = Integer.MIN_VALUE;
        BlockState[] palette = null;
        long[] data = null;
        while (true) {
            byte tag = reader.readByte();
            if (tag == NbtReader.TAG_END) {
                break;
            }
            if (tag == NbtReader.TAG_BYTE && reader.nameAtCursorEquals(NAME_Y)) {
                reader.skipBytes(2 + NAME_Y.length);
                y = reader.readByte();
            } else if (tag == NbtReader.TAG_COMPOUND && reader.nameAtCursorEquals(NAME_BLOCK_STATES)) {
                reader.skipBytes(2 + NAME_BLOCK_STATES.length);
                BlockStates states = readBlockStates(reader);
                palette = states.palette();
                data = states.data();
            } else {
                reader.skipString();
                reader.skipPayload(tag);
            }
        }
        int index = y - minSectionY;
        if (palette == null || index < 0 || index >= sectionStates.length) {
            return false;
        }
        sectionStates[index] = palette;
        sectionData[index] = data;
        sectionBits[index] = data == null ? 0 : Math.max(4, 32 - Integer.numberOfLeadingZeros(palette.length - 1));
        if (index > highestSection) {
            this.highestSection = index;
        }
        return true;
    }

    private @NotNull BlockStates readBlockStates(@NotNull NbtReader reader) throws IOException {
        BlockState[] palette = null;
        long[] data = null;
        while (true) {
            byte tag = reader.readByte();
            if (tag == NbtReader.TAG_END) {
                return new BlockStates(palette, data);
            }
            if (tag == NbtReader.TAG_LIST && reader.nameAtCursorEquals(NAME_PALETTE)) {
                reader.skipBytes(2 + NAME_PALETTE.length);
                palette = readPalette(reader);
            } else if (tag == NbtReader.TAG_LONG_ARRAY && reader.nameAtCursorEquals(NAME_DATA)) {
                reader.skipBytes(2 + NAME_DATA.length);
                data = reader.readLongArray(reader.readInt());
            } else {
                reader.skipString();
                reader.skipPayload(tag);
            }
        }
    }

    private @NotNull BlockState @NotNull [] readPalette(@NotNull NbtReader reader) throws IOException {
        byte elementType = reader.readByte();
        int count = reader.readInt();
        BlockState[] states = new BlockState[Math.max(count, 0)];
        if (count <= 0) {
            return states;
        }
        if (elementType == NbtReader.TAG_STRING) {
            for (int i = 0; i < count; i++) {
                states[i] = resolve(reader.readStringAlloc());
            }
            return states;
        }
        if (elementType != NbtReader.TAG_COMPOUND) {
            throw new IOException("unexpected palette element type " + elementType);
        }
        for (int i = 0; i < count; i++) {
            states[i] = readPaletteEntry(reader);
        }
        return states;
    }

    private @NotNull BlockState readPaletteEntry(@NotNull NbtReader reader) throws IOException {
        BlockState state = Blocks.AIR.defaultBlockState();
        while (true) {
            byte tag = reader.readByte();
            if (tag == NbtReader.TAG_END) {
                return state;
            }
            if (tag == NbtReader.TAG_STRING && nameKey(reader)) {
                state = resolve(reader.readStringAlloc());
            } else {
                reader.skipString();
                reader.skipPayload(tag);
            }
        }
    }

    @Override
    public @Nullable BlockState block(int localX, int worldY, int localZ) {
        int index = (worldY >> 4) - minSectionY;
        if (index < 0 || index >= sectionStates.length) {
            return null;
        }
        BlockState[] palette = sectionStates[index];
        if (palette == null) {
            return null;
        }
        long[] data = sectionData[index];
        if (data == null) {
            return palette.length == 0 ? null : palette[0];
        }
        int bits = sectionBits[index];
        int valuesPerLong = 64 / bits;
        int blockIndex = localX | (localZ << 4) | ((worldY & 15) << 8);
        long packed = data[blockIndex / valuesPerLong];
        int bitOffset = (blockIndex % valuesPerLong) * bits;
        int paletteIndex = (int) ((packed >> bitOffset) & ((1L << bits) - 1));
        return paletteIndex < palette.length ? palette[paletteIndex] : null;
    }

    private record BlockStates(@Nullable BlockState[] palette, long @Nullable [] data) {
    }
}
