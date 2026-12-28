package com.gtnewhorizons.angelica.glsm.shader;

import org.junit.jupiter.api.Test;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ShaderCacheIOTest {

    @Test
    void damagedElementCountsAreRejectedBeforeAllocation() {
        final ByteBuffer ints = ByteBuffer.allocate(8);
        ints.putInt(2).putInt(1).flip();
        assertThrows(BufferUnderflowException.class, () -> ShaderCacheIO.readInts(ints));

        final ByteBuffer strings = ByteBuffer.allocate(8);
        strings.putInt(2).putInt(0).flip();
        assertThrows(BufferUnderflowException.class, () -> ShaderCacheIO.readStrSet(strings));

        final ByteBuffer map = ByteBuffer.allocate(12);
        map.putInt(2).putInt(0).putInt(0).flip();
        assertThrows(BufferUnderflowException.class, () -> ShaderCacheIO.readIntsByName(map));
    }

    @Test
    void damagedStringLengthsAreRejected() {
        final ByteBuffer negative = ByteBuffer.allocate(Integer.BYTES);
        negative.putInt(-2).flip();
        assertThrows(BufferUnderflowException.class, () -> ShaderCacheIO.readStr(negative));

        final ByteBuffer truncated = ByteBuffer.allocate(2 * Integer.BYTES);
        truncated.putInt(5).put((byte) 1).flip();
        assertThrows(BufferUnderflowException.class, () -> ShaderCacheIO.readStr(truncated));
    }
}
