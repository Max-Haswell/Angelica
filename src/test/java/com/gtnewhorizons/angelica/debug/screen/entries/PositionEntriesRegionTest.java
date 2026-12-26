package com.gtnewhorizons.angelica.debug.screen.entries;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PositionEntriesRegionTest {

    @Test
    void regionFileNameMatchesVanillaDebugFormat() {
        // Examples straight from upstream issue #2370.
        assertEquals("r.-1.0.mca", PositionEntries.regionFileName(-1, 0));
        assertEquals("r.9.3.mca", PositionEntries.regionFileName(296, 102));
        assertEquals("r.0.0.mca", PositionEntries.regionFileName(0, 0));
        // Region boundaries, including negative chunks (arithmetic shift floors).
        assertEquals("r.0.0.mca", PositionEntries.regionFileName(31, 31));
        assertEquals("r.1.1.mca", PositionEntries.regionFileName(32, 32));
        assertEquals("r.-1.-1.mca", PositionEntries.regionFileName(-32, -1));
    }
}
