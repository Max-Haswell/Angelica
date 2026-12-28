package com.gtnewhorizons.angelica.spirv.link;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UniformNamesTest {

    @Test
    void removesArrayIndices() {
        assertEquals("uniform", UniformNames.withoutIndices("uniform[0][12]"));
        assertEquals(12, UniformNames.arrayIndex("uniform[12]"));
    }

    @Test
    void malformedNamesDoNotCauseInvalidSubstringOrDeleteOperations() {
        assertEquals("uniform[", UniformNames.withoutIndices("uniform["));
        assertEquals("uniform[0", UniformNames.withoutIndices("uniform[0"));
        assertEquals(-1, UniformNames.arrayIndex("uniform[]"));
    }
}
