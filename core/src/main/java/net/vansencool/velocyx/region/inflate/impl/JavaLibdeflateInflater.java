package net.vansencool.velocyx.region.inflate.impl;

import net.vansencool.velocyx.region.inflate.Inflater;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.zip.Adler32;

/**
 * Pure Java zlib inflater translated using AI from <a href="https://github.com/ebiggers/libdeflate">libdeflate</a> by Eric Biggers, MIT licensed.
 */
public final class JavaLibdeflateInflater implements Inflater {
    private static final VarHandle LONG = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);
    private static final int LITERAL = 0x80000000;
    private static final int EXCEPTIONAL = 0x8000;
    private static final int SUBTABLE = 0x4000;
    private static final int END_OF_BLOCK = 0x2000;
    private static final int INVALID_ENTRY = EXCEPTIONAL | 0x1000;
    private static final int LITLEN_BITS = 11;
    private static final int OFFSET_BITS = 8;
    private static final int PRECODE_BITS = 7;
    private static final int LITLEN_MASK = (1 << LITLEN_BITS) - 1;
    private static final int OFFSET_MASK = (1 << OFFSET_BITS) - 1;
    private static final int FAST_READ_MARGIN = 25;
    private static final int FAST_WRITE_MARGIN = 299;
    private static final int TABLE_PRECODE = 0;
    private static final int TABLE_LITLEN = 1;
    private static final int TABLE_OFFSET = 2;
    private static final int MAX_OUTPUT_BYTES = 16 * 1024 * 1024;
    private static final boolean VERIFY_ADLER = true;
    private static final int[] LENGTH_BASE = {3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258};
    private static final int[] LENGTH_EXTRA = {0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0};
    private static final int[] OFFSET_BASE = {1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577};
    private static final int[] OFFSET_EXTRA = {0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13};
    private static final int[] PRECODE_ORDER = {16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15};

    private final int[] litlenTable = new int[2048 + 288 * 16 + 16];
    private final int[] offsetTable = new int[256 + 32 * 128 + 16];
    private final int[] precodeTable = new int[128];
    private final byte[] lengths = new byte[288 + 32 + 138];
    private final byte[] precodeLengths = new byte[19];
    private final int[] counts = new int[16];
    private final int[] starts = new int[17];
    private final int[] sorted = new int[288];
    private final int[] reversed = new int[288];
    private final int[] subtableBits = new int[2048];
    private final int[] subtableStart = new int[2048];
    private final int[] longSlots = new int[2048];
    private final Adler32 adler = new Adler32();
    private byte[] scratch = new byte[1 << 18];
    private byte[] inputCopy = new byte[1 << 14];
    private byte[] source;
    private int inputPos;
    private int inputEnd;
    private int inputFastEnd;
    private int outputPos;
    private int outputFastEnd;
    private int overread;
    private int bitsleft;
    private long bitbuf;
    private int longCount;
    private boolean staticLoaded;

    /**
     * Throws when the two byte zlib header is missing or unsupported.
     */
    private static void checkHeader(byte @NotNull [] input, int offset, int length) {
        if (length < 6) {
            throw new StreamError("stream too short", false);
        }
        int header = ((input[offset] & 0xFF) << 8) | (input[offset + 1] & 0xFF);
        if (header % 31 != 0 || ((header >> 8) & 0xF) != 8 || (header >> 12) > 7 || ((header >> 5) & 1) != 0) {
            throw new StreamError("bad zlib header", false);
        }
    }

    /**
     * Packed table entry of a symbol with the given kind and code length.
     */
    private static int entryFor(int kind, int symbol, int codeLength) {
        if (kind == TABLE_PRECODE) {
            return (symbol << 16) | codeLength;
        }
        if (kind == TABLE_LITLEN) {
            if (symbol < 256) {
                return LITERAL | (symbol << 16) | (codeLength << 8) | codeLength;
            }
            if (symbol == 256) {
                return EXCEPTIONAL | END_OF_BLOCK | (codeLength << 8) | codeLength;
            }
            if (symbol <= 285) {
                int index = symbol - 257;
                return (LENGTH_BASE[index] << 16) | (codeLength << 8) | (codeLength + LENGTH_EXTRA[index]);
            }
            return INVALID_ENTRY;
        }
        if (symbol < 30) {
            return (OFFSET_BASE[symbol] << 16) | (codeLength << 8) | (codeLength + OFFSET_EXTRA[symbol]);
        }
        return INVALID_ENTRY;
    }

    /**
     * Base value of a length or offset entry plus its extra bits taken from the saved bit buffer.
     */
    private static int entryValue(int entry, long saved) {
        return (entry >>> 16) + (int) ((saved & ((1L << entry) - 1)) >>> (entry >>> 8));
    }

    /**
     * Copies a match whose offset is at least 8 in words of eight bytes, writing past the end by up to 40 bytes.
     */
    private static void copyWide(byte @NotNull [] dst, int s, int d, int end) {
        int from = s;
        int to = d;
        do {
            LONG.set(dst, to, (long) LONG.get(dst, from));
            from += 8;
            to += 8;
            LONG.set(dst, to, (long) LONG.get(dst, from));
            from += 8;
            to += 8;
            LONG.set(dst, to, (long) LONG.get(dst, from));
            from += 8;
            to += 8;
            LONG.set(dst, to, (long) LONG.get(dst, from));
            from += 8;
            to += 8;
            LONG.set(dst, to, (long) LONG.get(dst, from));
            from += 8;
            to += 8;
        } while (to < end);
    }

    /**
     * Copies a match of offset 1 by repeating one byte eight bytes at a time.
     */
    private static void copySplat(byte @NotNull [] dst, int s, int d, int end) {
        int to = d;
        long splat = (dst[s] & 0xFFL) * 0x0101010101010101L;
        do {
            LONG.set(dst, to, splat);
            to += 8;
            LONG.set(dst, to, splat);
            to += 8;
            LONG.set(dst, to, splat);
            to += 8;
            LONG.set(dst, to, splat);
            to += 8;
        } while (to < end);
    }

    /**
     * Copies a match whose offset is 2 to 7 by stepping the source and destination by the offset.
     */
    private static void copyOverlap(byte @NotNull [] dst, int s, int d, int end, int offset) {
        int from = s;
        int to = d;
        LONG.set(dst, to, (long) LONG.get(dst, from));
        from += offset;
        to += offset;
        LONG.set(dst, to, (long) LONG.get(dst, from));
        from += offset;
        to += offset;
        do {
            LONG.set(dst, to, (long) LONG.get(dst, from));
            from += offset;
            to += offset;
            LONG.set(dst, to, (long) LONG.get(dst, from));
            from += offset;
            to += offset;
        } while (to < end);
    }

    @Override
    public int inflate(@NotNull ByteBuffer compressedIn) throws IOException {
        int length = compressedIn.remaining();
        byte[] input;
        int offset;
        if (compressedIn.hasArray()) {
            input = compressedIn.array();
            offset = compressedIn.arrayOffset() + compressedIn.position();
        } else {
            if (inputCopy.length < length) {
                inputCopy = new byte[Math.max(length, inputCopy.length * 2)];
            }
            compressedIn.duplicate().get(inputCopy, 0, length);
            input = inputCopy;
            offset = 0;
        }
        while (true) {
            try {
                return decode(input, offset, length);
            } catch (StreamError failure) {
                if (!failure.full) {
                    throw new IOException("invalid zlib stream: " + failure.getMessage());
                }
                if (scratch.length >= MAX_OUTPUT_BYTES) {
                    throw new IOException("inflated output exceeded max " + MAX_OUTPUT_BYTES + " bytes");
                }
                scratch = new byte[scratch.length * 2];
            }
        }
    }

    @Override
    public int copyStored(@NotNull ByteBuffer stored, int length) {
        if (scratch.length < length) {
            scratch = new byte[Math.max(length, scratch.length * 2)];
        }
        stored.get(scratch, 0, length);
        return length;
    }

    @Override
    public void close() {
    }

    @Override
    public byte @NotNull [] scratch() {
        return scratch;
    }

    /**
     * Decodes one zlib stream into the scratch buffer and returns the output length.
     */
    private int decode(byte @NotNull [] input, int offset, int length) {
        checkHeader(input, offset, length);
        source = input;
        inputPos = offset + 2;
        inputEnd = offset + length - 4;
        inputFastEnd = inputEnd - Math.min(inputEnd - inputPos, FAST_READ_MARGIN);
        outputPos = 0;
        outputFastEnd = scratch.length - Math.min(scratch.length, FAST_WRITE_MARGIN);
        overread = 0;
        bitbuf = 0;
        bitsleft = 0;
        staticLoaded = false;
        blocks();
        if (VERIFY_ADLER) {
            verifyChecksum(input);
        }
        return outputPos;
    }

    /**
     * Throws when the Adler32 of the output differs from the four byte trailer.
     */
    private void verifyChecksum(byte @NotNull [] input) {
        adler.reset();
        adler.update(scratch, 0, outputPos);
        int p = inputPos;
        int expected = ((input[p] & 0xFF) << 24) | ((input[p + 1] & 0xFF) << 16) | ((input[p + 2] & 0xFF) << 8) | (input[p + 3] & 0xFF);
        if ((int) adler.getValue() != expected) {
            throw new StreamError("adler32 mismatch", false);
        }
    }

    /**
     * Tops up the bit buffer to at least 56 bits, reading past the input end as zeros up to a limit.
     */
    private void refill() {
        if (inputEnd - inputPos >= 8) {
            bitbuf |= (long) LONG.get(source, inputPos) << bitsleft;
            inputPos += 7 - ((bitsleft >>> 3) & 7);
            bitsleft |= 56;
        } else {
            while ((bitsleft & 0xFF) < 56) {
                if (inputPos != inputEnd) {
                    bitbuf |= (source[inputPos++] & 0xFFL) << bitsleft;
                } else if (++overread > 8) {
                    throw new StreamError("input ended early", false);
                }
                bitsleft += 8;
            }
        }
    }

    /**
     * Decodes deflate blocks until the final block ends.
     */
    private void blocks() {
        for (; ; ) {
            refill();
            boolean last = (bitbuf & 1) != 0;
            int type = (int) (bitbuf >>> 1) & 3;
            if (type == 2) {
                readDynamic();
            } else if (type == 0) {
                stored();
                if (last) {
                    break;
                }
                continue;
            } else if (type == 1) {
                bitbuf >>>= 3;
                bitsleft -= 3;
                if (!staticLoaded) {
                    buildStatic();
                }
            } else {
                throw new StreamError("bad block type", false);
            }
            if (!fastLoop()) {
                genericLoop();
            }
            if (last) {
                break;
            }
        }
        bitsleft &= 0xFF;
        if (overread > (bitsleft >> 3)) {
            throw new StreamError("input ended early", false);
        }
        inputPos -= (bitsleft >> 3) - overread;
    }

    /**
     * Copies an uncompressed block into the output.
     */
    private void stored() {
        bitsleft -= 3;
        bitsleft &= 0xFF;
        if (overread > (bitsleft >> 3)) {
            throw new StreamError("input ended early", false);
        }
        inputPos -= (bitsleft >> 3) - overread;
        overread = 0;
        bitbuf = 0;
        bitsleft = 0;
        if (inputEnd - inputPos < 4) {
            throw new StreamError("bad stored header", false);
        }
        int length = (source[inputPos] & 0xFF) | ((source[inputPos + 1] & 0xFF) << 8);
        int complement = (source[inputPos + 2] & 0xFF) | ((source[inputPos + 3] & 0xFF) << 8);
        inputPos += 4;
        if (length != (~complement & 0xFFFF)) {
            throw new StreamError("bad stored length", false);
        }
        if (length > scratch.length - outputPos) {
            throw new StreamError("output full", true);
        }
        if (length > inputEnd - inputPos) {
            throw new StreamError("input ended early", false);
        }
        System.arraycopy(source, inputPos, scratch, outputPos, length);
        inputPos += length;
        outputPos += length;
    }

    /**
     * Builds the fixed literal and offset tables.
     */
    private void buildStatic() {
        int i = 0;
        for (; i < 144; i++) {
            lengths[i] = 8;
        }
        for (; i < 256; i++) {
            lengths[i] = 9;
        }
        for (; i < 280; i++) {
            lengths[i] = 7;
        }
        for (; i < 288; i++) {
            lengths[i] = 8;
        }
        for (; i < 320; i++) {
            lengths[i] = 5;
        }
        if (!build(lengths, 0, 288, LITLEN_BITS, litlenTable, TABLE_LITLEN) || !build(lengths, 288, 32, OFFSET_BITS, offsetTable, TABLE_OFFSET)) {
            throw new StreamError("bad static tables", false);
        }
        staticLoaded = true;
    }

    /**
     * Reads the header of a dynamic block and builds its literal and offset tables.
     */
    private void readDynamic() {
        int litlenCount = 257 + ((int) (bitbuf >>> 3) & 31);
        int offsetCount = 1 + ((int) (bitbuf >>> 8) & 31);
        int precodeCount = 4 + ((int) (bitbuf >>> 13) & 15);
        bitbuf >>>= 17;
        bitsleft -= 17;
        readPrecode(precodeCount);
        readCodeLengths(litlenCount + offsetCount);
        staticLoaded = false;
        if (!build(lengths, 0, litlenCount, LITLEN_BITS, litlenTable, TABLE_LITLEN) || !build(lengths, litlenCount, offsetCount, OFFSET_BITS, offsetTable, TABLE_OFFSET)) {
            throw new StreamError("bad tables", false);
        }
    }

    /**
     * Reads the code length code lengths and builds the precode table.
     */
    private void readPrecode(int precodeCount) {
        Arrays.fill(precodeLengths, (byte) 0);
        for (int i = 0; i < precodeCount; i++) {
            if ((bitsleft & 0xFF) < 3) {
                refill();
            }
            precodeLengths[PRECODE_ORDER[i]] = (byte) ((int) bitbuf & 7);
            bitbuf >>>= 3;
            bitsleft -= 3;
        }
        if (!build(precodeLengths, 0, 19, PRECODE_BITS, precodeTable, TABLE_PRECODE)) {
            throw new StreamError("bad precode", false);
        }
    }

    /**
     * Reads the literal and offset code lengths through the precode.
     */
    private void readCodeLengths(int total) {
        int i = 0;
        do {
            if ((bitsleft & 0xFF) < 14) {
                refill();
            }
            int entry = precodeTable[(int) bitbuf & 127];
            if ((entry & EXCEPTIONAL) != 0) {
                throw new StreamError("bad precode symbol", false);
            }
            bitbuf >>>= entry;
            bitsleft -= entry;
            int symbol = entry >>> 16;
            if (symbol < 16) {
                lengths[i++] = (byte) symbol;
                continue;
            }
            if (symbol == 16) {
                if (i == 0) {
                    throw new StreamError("repeat without previous length", false);
                }
                byte value = lengths[i - 1];
                int repeat = 3 + ((int) bitbuf & 3);
                bitbuf >>>= 2;
                bitsleft -= 2;
                for (int k = 0; k < 6; k++) {
                    lengths[i + k] = value;
                }
                i += repeat;
            } else if (symbol == 17) {
                int repeat = 3 + ((int) bitbuf & 7);
                bitbuf >>>= 3;
                bitsleft -= 3;
                for (int k = 0; k < 10; k++) {
                    lengths[i + k] = 0;
                }
                i += repeat;
            } else {
                int repeat = 11 + ((int) bitbuf & 127);
                bitbuf >>>= 7;
                bitsleft -= 7;
                Arrays.fill(lengths, i, i + repeat, (byte) 0);
                i += repeat;
            }
        } while (i < total);
        if (i != total) {
            throw new StreamError("bad code lengths", false);
        }
    }

    /**
     * Builds a decode table with subtables from code lengths, returning false when the lengths are invalid.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean build(byte @NotNull [] codeLengths, int base, int count, int tableBits, int @NotNull [] table, int kind) {
        int left = countLengths(codeLengths, base, count);
        if (left < 0) {
            return false;
        }
        int total = sortSymbols(codeLengths, base, count);
        reverseCodes();
        int size = 1 << tableBits;
        if (left != 0) {
            Arrays.fill(table, 0, size, INVALID_ENTRY);
        }
        if (hasLongCodes(tableBits)) {
            int next = sizeSubtables(codeLengths, base, tableBits, size, total, table);
            if (next > table.length) {
                clearSubtables();
                return false;
            }
            if (left != 0) {
                Arrays.fill(table, size, next, INVALID_ENTRY);
            }
        }
        fillEntries(codeLengths, base, tableBits, size, total, table, kind);
        clearSubtables();
        return true;
    }

    /**
     * Counts the codes of each length and returns the unused code space, or minus one when the lengths oversubscribe it.
     */
    private int countLengths(byte @NotNull [] codeLengths, int base, int count) {
        Arrays.fill(counts, 0);
        for (int i = 0; i < count; i++) {
            counts[codeLengths[base + i]]++;
        }
        counts[0] = 0;
        int left = 1;
        for (int bits = 1; bits <= 15; bits++) {
            left <<= 1;
            left -= counts[bits];
            if (left < 0) {
                return -1;
            }
        }
        return left;
    }

    /**
     * Sorts the symbols by code length then value and returns how many have a code.
     */
    private int sortSymbols(byte @NotNull [] codeLengths, int base, int count) {
        starts[1] = 0;
        for (int bits = 1; bits < 15; bits++) {
            starts[bits + 1] = starts[bits] + counts[bits];
        }
        int total = starts[15] + counts[15];
        for (int i = 0; i < count; i++) {
            int bits = codeLengths[base + i];
            if (bits != 0) {
                sorted[starts[bits]++] = i;
            }
        }
        return total;
    }

    /**
     * Computes each sorted symbol's code with its bits reversed to match the bit buffer order.
     */
    private void reverseCodes() {
        int code = 0;
        int k = 0;
        for (int bits = 1; bits <= 15; bits++) {
            for (int c = 0; c < counts[bits]; c++, k++) {
                reversed[k] = Integer.reverse(code + c) >>> (32 - bits);
            }
            code = (code + counts[bits]) << 1;
        }
    }

    /**
     * Whether any code is longer than the main table index.
     */
    private boolean hasLongCodes(int tableBits) {
        for (int bits = tableBits + 1; bits <= 15; bits++) {
            if (counts[bits] != 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Allocates one subtable per main table slot that has longer codes and returns the table size so far.
     */
    private int sizeSubtables(byte @NotNull [] codeLengths, int base, int tableBits, int size, int total, int @NotNull [] table) {
        int mask = size - 1;
        longCount = 0;
        for (int j = 0; j < total; j++) {
            int bits = codeLengths[base + sorted[j]];
            if (bits > tableBits) {
                int slot = reversed[j] & mask;
                int needed = bits - tableBits;
                if (subtableBits[slot] == 0) {
                    longSlots[longCount++] = slot;
                }
                if (needed > subtableBits[slot]) {
                    subtableBits[slot] = needed;
                }
            }
        }
        int next = size;
        for (int k = 0; k < longCount; k++) {
            int slot = longSlots[k];
            int subBits = subtableBits[slot];
            subtableStart[slot] = next;
            table[slot] = EXCEPTIONAL | SUBTABLE | (next << 16) | (subBits << 8) | tableBits;
            next += 1 << subBits;
        }
        return next;
    }

    /**
     * Writes the entry of every symbol into the main table or its subtable.
     */
    private void fillEntries(byte @NotNull [] codeLengths, int base, int tableBits, int size, int total, int @NotNull [] table, int kind) {
        int mask = size - 1;
        for (int j = 0; j < total; j++) {
            int symbol = sorted[j];
            int bits = codeLengths[base + symbol];
            int pattern = reversed[j];
            if (bits <= tableBits) {
                int entry = entryFor(kind, symbol, bits);
                for (int x = pattern; x < size; x += 1 << bits) {
                    table[x] = entry;
                }
            } else {
                int slot = pattern & mask;
                int subBits = subtableBits[slot];
                int codeLength = bits - tableBits;
                int entry = entryFor(kind, symbol, codeLength);
                int start = subtableStart[slot];
                for (int x = pattern >>> tableBits; x < (1 << subBits); x += 1 << codeLength) {
                    table[start + x] = entry;
                }
            }
        }
    }

    /**
     * Resets the subtable sizes of the slots the last build touched.
     */
    private void clearSubtables() {
        for (int k = 0; k < longCount; k++) {
            subtableBits[longSlots[k]] = 0;
        }
        longCount = 0;
    }

    /**
     * Decodes symbols with a bounds checked loop near the ends of the input and output.
     */
    private void genericLoop() {
        final byte[] dst = scratch;
        for (; ; ) {
            refill();
            int entry = litlenTable[(int) bitbuf & LITLEN_MASK];
            long saved = bitbuf;
            bitbuf >>>= entry;
            bitsleft -= entry;
            if ((entry & SUBTABLE) != 0) {
                entry = litlenTable[(entry >>> 16) + (int) (bitbuf & ((1L << ((entry >>> 8) & 0x3F)) - 1))];
                saved = bitbuf;
                bitbuf >>>= entry;
                bitsleft -= entry;
            }
            if (entry < 0) {
                if (outputPos >= dst.length) {
                    throw new StreamError("output full", true);
                }
                dst[outputPos++] = (byte) (entry >>> 16);
                continue;
            }
            if ((entry & EXCEPTIONAL) != 0) {
                if ((entry & END_OF_BLOCK) != 0) {
                    return;
                }
                throw new StreamError("bad literal or length symbol", false);
            }
            int length = entryValue(entry, saved);
            if (length > dst.length - outputPos) {
                throw new StreamError("output full", true);
            }
            entry = offsetTable[(int) bitbuf & OFFSET_MASK];
            if ((entry & SUBTABLE) != 0) {
                bitbuf >>>= entry;
                bitsleft -= entry;
                entry = offsetTable[(entry >>> 16) + (int) (bitbuf & ((1L << ((entry >>> 8) & 0x3F)) - 1))];
            }
            if ((entry & EXCEPTIONAL) != 0) {
                throw new StreamError("bad offset symbol", false);
            }
            saved = bitbuf;
            bitbuf >>>= entry;
            bitsleft -= entry;
            int offset = entryValue(entry, saved);
            if (offset > outputPos) {
                throw new StreamError("offset before output start", false);
            }
            int s = outputPos - offset;
            int d = outputPos;
            outputPos += length;
            while (d < outputPos) {
                dst[d++] = dst[s++];
            }
        }
    }

    /**
     * Decodes symbols without bounds checks while enough input and output room remains, returning true at the end of the block.
     */
    private boolean fastLoop() {
        final byte[] src = source;
        final byte[] dst = scratch;
        final int[] lt = litlenTable;
        final int[] ot = offsetTable;
        int in = inputPos;
        int out = outputPos;
        long buffer = bitbuf;
        int bits = bitsleft;
        final int fastIn = inputFastEnd;
        final int fastOut = outputFastEnd;
        if (in >= fastIn || out >= fastOut) {
            return false;
        }
        buffer |= (long) LONG.get(src, in) << bits;
        in += 7 - ((bits >>> 3) & 7);
        bits |= 56;
        int entry = lt[(int) buffer & LITLEN_MASK];
        boolean endOfBlock = false;
        do {
            long saved = buffer;
            buffer >>>= entry;
            bits -= entry;
            if (entry < 0) {
                dst[out++] = (byte) (entry >>> 16);
                entry = lt[(int) buffer & LITLEN_MASK];
                if (entry < 0) {
                    buffer >>>= entry;
                    bits -= entry;
                    dst[out++] = (byte) (entry >>> 16);
                    entry = lt[(int) buffer & LITLEN_MASK];
                    if (entry < 0) {
                        buffer >>>= entry;
                        bits -= entry;
                        dst[out++] = (byte) (entry >>> 16);
                        entry = lt[(int) buffer & LITLEN_MASK];
                    }
                }
                buffer |= (long) LONG.get(src, in) << bits;
                in += 7 - ((bits >>> 3) & 7);
                bits |= 56;
                continue;
            }
            if ((entry & EXCEPTIONAL) != 0) {
                if ((entry & SUBTABLE) == 0) {
                    if ((entry & END_OF_BLOCK) != 0) {
                        endOfBlock = true;
                        break;
                    }
                    throw new StreamError("bad literal or length symbol", false);
                }
                entry = lt[(entry >>> 16) + (int) (buffer & ((1L << ((entry >>> 8) & 0x3F)) - 1))];
                saved = buffer;
                buffer >>>= entry;
                bits -= entry;
                if (entry < 0) {
                    byte literal = (byte) (entry >>> 16);
                    entry = lt[(int) buffer & LITLEN_MASK];
                    buffer |= (long) LONG.get(src, in) << bits;
                    in += 7 - ((bits >>> 3) & 7);
                    bits |= 56;
                    dst[out++] = literal;
                    continue;
                }
                if ((entry & EXCEPTIONAL) != 0) {
                    if ((entry & END_OF_BLOCK) != 0) {
                        endOfBlock = true;
                        break;
                    }
                    throw new StreamError("bad literal or length symbol", false);
                }
            }
            int length = entryValue(entry, saved);
            int offsetEntry = ot[(int) buffer & OFFSET_MASK];
            if ((offsetEntry & EXCEPTIONAL) != 0) {
                if ((offsetEntry & SUBTABLE) == 0) {
                    throw new StreamError("bad offset symbol", false);
                }
                buffer >>>= offsetEntry;
                bits -= offsetEntry;
                offsetEntry = ot[(offsetEntry >>> 16) + (int) (buffer & ((1L << ((offsetEntry >>> 8) & 0x3F)) - 1))];
                if ((offsetEntry & EXCEPTIONAL) != 0) {
                    throw new StreamError("bad offset symbol", false);
                }
            }
            saved = buffer;
            buffer >>>= offsetEntry;
            bits -= offsetEntry;
            int offset = entryValue(offsetEntry, saved);
            if (offset > out) {
                throw new StreamError("offset before output start", false);
            }
            int s = out - offset;
            int d = out;
            out += length;
            buffer |= (long) LONG.get(src, in) << bits;
            in += 7 - ((bits >>> 3) & 7);
            bits |= 56;
            entry = lt[(int) buffer & LITLEN_MASK];
            if (offset >= 8) {
                copyWide(dst, s, d, out);
            } else if (offset == 1) {
                copySplat(dst, s, d, out);
            } else {
                copyOverlap(dst, s, d, out, offset);
            }
        } while (in < fastIn && out < fastOut);
        inputPos = in;
        outputPos = out;
        bitbuf = buffer;
        bitsleft = bits;
        return endOfBlock;
    }

    /**
     * Stackless error raised when the stream is invalid or the output buffer is too small.
     */
    private static final class StreamError extends RuntimeException {
        private final boolean full;

        private StreamError(@NotNull String message, boolean full) {
            super(message, null, false, false);
            this.full = full;
        }
    }
}
