package net.coderbot.iris.shadows.frustum;

/**
 * The DH-independent part of a shadow culling frustum.
 *
 * <p>The optional Distant Horizons adapter uses these primitive methods so the
 * frustum classes themselves never need to reference the DH API. This is
 * important because they can be loaded before FML has installed its optional
 * annotation transformer.</p>
 */
public interface DhCullingFrustumDelegate {
    void updateDh(int worldMinBlockY, int worldMaxBlockY);

    boolean intersectsDh(int lodBlockPosMinX, int lodBlockPosMinZ, int lodBlockWidth);
}
