package com.gtnewhorizons.angelica.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class VanillaMipmapGeneratorTest {

    @Test
    void transparentPixelsBeyondFirstMipLevelDoNotContributeColor() {
        final int[][] first = {
            {
                0xFFFF0000, 0x00FF0000,
                0xFF0000FF, 0x00000000
            }
        };
        final int[][] differentTransparentColors = {
            {
                0xFFFF0000, 0x0000FF00,
                0xFF0000FF, 0x00FFFFFF
            }
        };

        final int[] firstMip = VanillaMipmapGenerator.generateMipLevels(1, 2, first)[1];
        final int[] secondMip = VanillaMipmapGenerator.generateMipLevels(1, 2, differentTransparentColors)[1];

        assertArrayEquals(firstMip, secondMip,
            "Fully transparent pixels must not contribute their RGB channels to mipmap blending");
    }
}
