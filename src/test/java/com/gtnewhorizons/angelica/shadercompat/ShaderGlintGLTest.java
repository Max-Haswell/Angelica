package com.gtnewhorizons.angelica.shadercompat;

import com.gtnewhorizons.angelica.glsm.GLCoreTest;
import com.gtnewhorizons.angelica.glsm.testutil.Reflect;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@GLCoreTest
class ShaderGlintGLTest {

    @BeforeEach
    void setUpMask() {
        ShaderGlint.invalidate();
        Reflect.setStatic(ShaderGlint.class, "maskLoaded", true);
        Reflect.setStatic(ShaderGlint.class, "maskFailed", false);
        Reflect.setStatic(ShaderGlint.class, "maskW", 1);
        Reflect.setStatic(ShaderGlint.class, "maskH", 1);
        Reflect.setStatic(ShaderGlint.class, "maskLum", new int[] { 255 });
        final ByteBuffer buffer = BufferUtils.createByteBuffer(4);
        Reflect.setStatic(ShaderGlint.class, "tintBuffer", buffer);
    }

    @AfterEach
    void clearMask() {
        ShaderGlint.invalidate();
    }

    @Test
    void tintIdentitySurvivesLruEviction() {
        final int first = tint(1.0f, 0.0f, 0.0f);
        assertNotEquals(ShaderGlint.NO_TINT, first);

        // Fill the cache and force the first color out of it.
        for (int i = 1; i <= ShaderGlint.TINT_SLOTS; i++) {
            assertNotEquals(ShaderGlint.NO_TINT, tint((i + 1) / 255.0f, 0.0f, 0.0f));
        }

        assertEquals(first, tint(1.0f, 0.0f, 0.0f),
            "A draw command must keep the same logical tint after its texture is evicted");
    }

    private static int tint(float red, float green, float blue) {
        return Reflect.invokeStatic(ShaderGlint.class, "tintSlot",
            new Class[] { float.class, float.class, float.class }, red, green, blue);
    }
}
