package net.vansencool.velocyx.region.nbt;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Cursor over a byte buffer reading big endian NBT primitives.
 */
public final class NbtReader {
    public static final byte TAG_END = 0;
    public static final byte TAG_BYTE = 1;
    public static final byte TAG_SHORT = 2;
    public static final byte TAG_INT = 3;
    public static final byte TAG_LONG = 4;
    public static final byte TAG_FLOAT = 5;
    public static final byte TAG_DOUBLE = 6;
    public static final byte TAG_BYTE_ARRAY = 7;
    public static final byte TAG_STRING = 8;
    public static final byte TAG_LIST = 9;
    public static final byte TAG_COMPOUND = 10;
    public static final byte TAG_INT_ARRAY = 11;
    public static final byte TAG_LONG_ARRAY = 12;
    private byte[] buffer = new byte[0];
    private int position;
    private int limit;

    /**
     * UTF-8 bytes of a name for cursor comparison.
     */
    public static byte @NotNull [] nameBytes(@NotNull String name) {
        return name.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Points the cursor at a region of the buffer.
     */
    public void wrap(byte @NotNull [] data, int offset, int length) {
        this.buffer = data;
        this.position = offset;
        this.limit = offset + length;
    }

    /**
     * Reads one signed byte.
     */
    public byte readByte() {
        return buffer[position++];
    }

    /**
     * Reads one unsigned 16 bit value.
     */
    public int readU16() {
        int b0 = buffer[position++] & 0xFF;
        int b1 = buffer[position++] & 0xFF;
        return (b0 << 8) | b1;
    }

    /**
     * Reads one signed 32 bit value.
     */
    public int readInt() {
        int b0 = buffer[position++] & 0xFF;
        int b1 = buffer[position++] & 0xFF;
        int b2 = buffer[position++] & 0xFF;
        int b3 = buffer[position++] & 0xFF;
        return (b0 << 24) | (b1 << 16) | (b2 << 8) | b3;
    }

    /**
     * Reads one signed 64 bit value.
     */
    public long readLong() {
        long value = 0L;
        for (int i = 0; i < 8; i++) {
            value = (value << 8) | (buffer[position++] & 0xFFL);
        }
        return value;
    }

    /**
     * Advances past the given byte count.
     */
    public void skipBytes(int count) {
        this.position += count;
    }

    /**
     * Advances past a length prefixed string.
     */
    public void skipString() {
        int len = readU16();
        this.position += len;
    }

    /**
     * Reads a length prefixed UTF-8 string.
     */
    public @NotNull String readStringAlloc() {
        int len = readU16();
        String result = new String(buffer, position, len, StandardCharsets.UTF_8);
        this.position += len;
        return result;
    }

    /**
     * Peeks the length of the name at the cursor.
     */
    public int peekNameLength() {
        return ((buffer[position] & 0xFF) << 8) | (buffer[position + 1] & 0xFF);
    }

    /**
     * True when the name at the cursor equals the expected bytes.
     */
    public boolean nameAtCursorEquals(byte @NotNull [] expected) {
        int len = peekNameLength();
        if (len != expected.length) {
            return false;
        }
        for (int i = 0; i < len; i++) {
            if (buffer[position + 2 + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reads a long array of the given length.
     */
    public long @NotNull [] readLongArray(int count) {
        long[] array = new long[count];
        for (int i = 0; i < count; i++) {
            array[i] = readLong();
        }
        return array;
    }

    /**
     * Advances past a tag payload of the given type.
     */
    public void skipPayload(byte tagId) throws IOException {
        switch (tagId) {
            case TAG_BYTE -> position += 1;
            case TAG_SHORT -> position += 2;
            case TAG_INT, TAG_FLOAT -> position += 4;
            case TAG_LONG, TAG_DOUBLE -> position += 8;
            case TAG_BYTE_ARRAY -> skipBytes(readInt());
            case TAG_STRING -> skipString();
            case TAG_LIST -> skipList();
            case TAG_COMPOUND -> skipCompound();
            case TAG_INT_ARRAY -> skipBytes(readInt() * 4);
            case TAG_LONG_ARRAY -> skipBytes(readInt() * 8);
            default -> throw new IOException("unknown tag id " + tagId + " at position " + position);
        }
    }

    /**
     * Advances past a full compound.
     */
    public void skipCompound() throws IOException {
        while (true) {
            byte tag = readByte();
            if (tag == TAG_END) {
                return;
            }
            skipString();
            skipPayload(tag);
        }
    }

    /**
     * Advances past a full list.
     */
    public void skipList() throws IOException {
        byte elementType = readByte();
        int count = readInt();
        for (int i = 0; i < count; i++) {
            skipPayload(elementType);
        }
    }
}
