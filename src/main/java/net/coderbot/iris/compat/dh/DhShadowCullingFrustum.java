package net.coderbot.iris.compat.dh;

import com.seibel.distanthorizons.api.interfaces.override.rendering.IDhApiShadowCullingFrustum;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import net.coderbot.iris.shadows.frustum.DhCullingFrustumDelegate;

import java.util.Objects;

/**
 * DH-only adapter for Angelica's shadow frustums.
 *
 * <p>This class must only be loaded when Distant Horizons is present. The
 * frustum implementations deliberately do not implement the DH interface
 * directly: early mixin/startup loading can otherwise fail before FML has a
 * chance to strip optional interfaces.</p>
 */
public final class DhShadowCullingFrustum implements IDhApiShadowCullingFrustum {
    private DhCullingFrustumDelegate delegate;

    public void setDelegate(DhCullingFrustumDelegate delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public void update(int worldMinBlockY, int worldMaxBlockY, DhApiMat4f worldViewProjection) {
        delegate.updateDh(worldMinBlockY, worldMaxBlockY);
    }

    @Override
    public boolean intersects(int lodBlockPosMinX, int lodBlockPosMinZ, int lodBlockWidth, int lodDetailLevel) {
        return delegate.intersectsDh(lodBlockPosMinX, lodBlockPosMinZ, lodBlockWidth);
    }
}
