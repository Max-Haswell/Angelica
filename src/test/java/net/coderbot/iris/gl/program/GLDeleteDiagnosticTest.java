package net.coderbot.iris.gl.program;

import com.gtnewhorizons.angelica.glsm.GLSMPrograms;
import com.gtnewhorizons.angelica.glsm.GLCoreTest;
import com.gtnewhorizons.angelica.glsm.testutil.Reflect;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.util.ArrayDeque;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Временный диагностический тест CI: всегда падает с сообщением, содержащим
 * наблюдаемое поведение драйвера (аннотация checks API — единственный канал,
 * читаемый из этой среды). Удаляется после диагностики.
 */
@GLCoreTest
class GLDeleteDiagnosticTest {

    private static final String VERTEX = "#version 330 core\nout vec2 uv;\nvoid main() { uv = vec2(0.5); gl_Position = vec4(0.0); }";
    private static final String FRAGMENT = "#version 330 core\nin vec2 uv;\nout vec4 color;\nvoid main() { color = vec4(uv, 0.0, 1.0); }";

    @Test
    void reportGlDeleteBehavior() {
        final int currentBefore = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);

        final boolean requestedOk = ProgramRequests.request("pass", VERTEX, null, null, null, FRAGMENT);
        final Map<?, ArrayDeque<?>> pending = Reflect.getStatic(ProgramRequests.class, "pending");
        final int pendingSize = pending.size();
        int requested = -1;
        if (pendingSize == 1) {
            requested = (Integer) Reflect.get(pending.values().iterator().next().getFirst(), "program");
        }
        final boolean isBefore = GLSMPrograms.glIsProgram(requested);
        ProgramRequests.discardLeftovers();
        final boolean isAfter = GLSMPrograms.glIsProgram(requested);
        final int currentAfter = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);

        fail("DIAG currentBefore=" + currentBefore + " requestedOk=" + requestedOk + " requested=" + requested
            + " isBefore=" + isBefore + " isAfter=" + isAfter + " currentAfter=" + currentAfter);
    }
}
