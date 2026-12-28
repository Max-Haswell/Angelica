package com.gtnewhorizons.angelica.glsm;

import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL20;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@GLCoreTest
class GlesUniformDefaultsTest {

    @Test
    void deletingShaderForgetsItsDefaults() {
        final int shader = GLSMPrograms.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        try {
            GlesUniformDefaults.sourced(shader, Map.of("scale", new int[] {1}));
            assertEquals(1, GlesUniformDefaults.of(shader).size());

            GLSMPrograms.glDeleteShader(shader);
            assertTrue(GlesUniformDefaults.of(shader).isEmpty(), "deleted shader retained its defaults");
        } finally {
            if (GLSMPrograms.glIsShader(shader)) GLSMPrograms.glDeleteShader(shader);
            GlesUniformDefaults.forgetDeletedShaders();
        }
    }
}
