package net.coderbot.iris.gl.program;

import com.gtnewhorizons.angelica.glsm.GLSMPrograms;
import com.gtnewhorizons.angelica.glsm.GLCoreTest;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Временный диагностический тест CI: всегда падает с сообщением, содержащим
 * наблюдаемое поведение драйвера (аннотация checks API — единственный канал,
 * читаемый из этой среды). Удаляется после диагностики.
 */
@GLCoreTest
class GLDeleteDiagnosticTest {

    @Test
    void reportGlDeleteBehavior() {
        final int p = GLSMPrograms.glCreateProgram();
        final boolean isBefore = GLSMPrograms.glIsProgram(p);
        GLSMPrograms.glDeleteProgram(p);
        final boolean isAfter = GLSMPrograms.glIsProgram(p);
        final int current = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        final String vendor = GL11.glGetString(GL11.GL_VENDOR);
        final String renderer = GL11.glGetString(GL11.GL_RENDERER);
        final String version = GL11.glGetString(GL11.GL_VERSION);
        final String backend = com.gtnewhorizons.angelica.glsm.backend.BackendManager.RENDER_BACKEND.getClass().getName();
        fail("DIAG isBefore=" + isBefore + " isAfter=" + isAfter + " current=" + current
            + " backend=" + backend + " vendor=" + vendor + " renderer=" + renderer + " gl=" + version);
    }
}
