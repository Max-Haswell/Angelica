package net.coderbot.iris.compat.dh;

import net.coderbot.iris.shadows.frustum.DhCullingFrustumDelegate;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DhShadowCullingFrustumTest {
    @Test
    void adapterDelegatesUpdateAndIntersection() {
        final List<String> calls = new ArrayList<>();
        final DhCullingFrustumDelegate delegate = new DhCullingFrustumDelegate() {
            @Override
            public void updateDh(int worldMinBlockY, int worldMaxBlockY) {
                calls.add("update:" + worldMinBlockY + ":" + worldMaxBlockY);
            }

            @Override
            public boolean intersectsDh(int lodBlockPosMinX, int lodBlockPosMinZ, int lodBlockWidth) {
                calls.add("intersects:" + lodBlockPosMinX + ":" + lodBlockPosMinZ + ":" + lodBlockWidth);
                return true;
            }
        };
        final DhShadowCullingFrustum adapter = new DhShadowCullingFrustum();
        adapter.setDelegate(delegate);

        adapter.update(12, 200, null);

        assertTrue(adapter.intersects(16, 32, 16, 4));
        assertEquals(2, calls.size());
        assertEquals("update:12:200", calls.get(0));
        assertEquals("intersects:16:32:16", calls.get(1));
    }

    @Test
    void adapterCanFollowAReusedFrustumInstance() {
        final DhShadowCullingFrustum adapter = new DhShadowCullingFrustum();
        final List<Integer> widths = new ArrayList<>();
        adapter.setDelegate(new DhCullingFrustumDelegate() {
            @Override
            public void updateDh(int worldMinBlockY, int worldMaxBlockY) {
            }

            @Override
            public boolean intersectsDh(int lodBlockPosMinX, int lodBlockPosMinZ, int lodBlockWidth) {
                widths.add(lodBlockWidth);
                return true;
            }
        });

        adapter.intersects(0, 0, 16, 0);
        adapter.setDelegate(new DhCullingFrustumDelegate() {
            @Override
            public void updateDh(int worldMinBlockY, int worldMaxBlockY) {
            }

            @Override
            public boolean intersectsDh(int lodBlockPosMinX, int lodBlockPosMinZ, int lodBlockWidth) {
                widths.add(lodBlockWidth * 2);
                return true;
            }
        });
        adapter.intersects(0, 0, 16, 0);

        assertEquals(2, widths.size());
        assertEquals(16, widths.get(0).intValue());
        assertEquals(32, widths.get(1).intValue());
    }
}
