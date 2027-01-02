package com.gtnewhorizons.angelica.rendering.tesr;

import com.gtnewhorizons.angelica.glsm.GLSMBuffers;
import com.gtnewhorizons.angelica.glsm.GLSMDraws;
import com.gtnewhorizons.angelica.glsm.GLSMMatrices;
import com.gtnewhorizons.angelica.glsm.GLSMTextures;
import com.gtnewhorizons.angelica.glsm.GLSMVertexInput;
import com.gtnewhorizons.angelica.glsm.GLStateManager;
import com.gtnewhorizons.angelica.glsm.hooks.BatchStateGuard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;

/** Uncaptured state changes draw the queued batch before the mutation takes effect. */
final class BatchStateFallback {
    private static final Runnable FLUSH = BatchStateFallback::flush;

    static void install() { BatchStateGuard.flush = FLUSH; }

    private static void flush() {
        final ModelPartBatcher models = ModelPartBatcher.INSTANCE;
        final TesrBatchRenderer tesrs = TesrBatchRenderer.INSTANCE;
        if (!models.isActive() && !tesrs.hasPendingGeometry()) return;
        // An already-excluded renderer (denied on an earlier frame) renders immediate, so
        // its uncaptured mutations cannot reorder its own geometry. Nothing needs to be
        // probed or recorded here; the only obligation left is draining geometry that
        // other renderers queued, before the mutation takes effect. Such renderers emit
        // many uncaptured calls per frame (texgen planes, texture-matrix edits), so this
        // fast path saves the per-call state save/restore in the steady state.
        if (BatchEligibility.insideExcludedScope()) {
            if (!models.hasQueuedGeometry() && !tesrs.hasQueuedGeometry()) return;
            final int drainMode = GLSMMatrices.getMatrixMode().getMode();
            final int drainUnit = GLSMTextures.getActiveTextureUnit();
            final int drainVao = GLSMVertexInput.getBoundVAO();
            final int drainBuffer = GLSMBuffers.getBoundVBO();
            try {
                GLSMMatrices.glMatrixMode(GL11.GL_MODELVIEW);
                TranslucentPeel.flush();
                models.flushForStateChange();
                tesrs.flushForStateChange();
            } finally {
                GLSMMatrices.glMatrixMode(drainMode);
                GLSMTextures.glActiveTexture(GL13.GL_TEXTURE0 + drainUnit);
                GLSMVertexInput.glBindVertexArray(drainVao);
                GLSMBuffers.glBindBuffer(GL15.GL_ARRAY_BUFFER, drainBuffer);
            }
            return;
        }
        // Pass setup may establish defaults after beginPass, before any renderer or queued draw.
        if (!models.hasQueuedGeometry() && !tesrs.hasQueuedGeometry() && !BatchEligibility.insideRenderer()) return;
        if (models.entityPassActive()) {
            final boolean inside = BatchEligibility.insideRenderer();
            GLStateManager.warnOnce("batch-fallback-entities:" + inside, "Uncaptured state change {} a renderer flushed the entity batch early",
                inside ? "inside" : "between", new Throwable());
        }
        final int mode = GLSMMatrices.getMatrixMode().getMode();
        final int unit = GLSMTextures.getActiveTextureUnit();
        final int vao = GLSMVertexInput.getBoundVAO();
        final int arrayBuffer = GLSMBuffers.getBoundVBO();
        BatchEligibility.onUncapturedState();
        final long before = GLSMDraws.drawCalls;
        try {
            GLSMMatrices.glMatrixMode(GL11.GL_MODELVIEW);
            if (models.hasQueuedGeometry() || tesrs.hasQueuedGeometry()) TranslucentPeel.flush();
            models.flushForStateChange();
            tesrs.flushForStateChange();
        } finally {
            GLSMMatrices.glMatrixMode(mode);
            GLSMTextures.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GLSMVertexInput.glBindVertexArray(vao);
            GLSMBuffers.glBindBuffer(GL15.GL_ARRAY_BUFFER, arrayBuffer);
            BatchEligibility.onBatchFlushed(GLSMDraws.drawCalls - before);
        }
    }
}
