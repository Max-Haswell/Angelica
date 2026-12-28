package net.coderbot.iris.shaderpack.include;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbsolutePackPathTest {

    @Test
    void rootLevelFileHasRootParent() {
        final AbsolutePackPath file = AbsolutePackPath.fromAbsolutePath("/final.fsh");

        assertEquals("/", file.parent().orElseThrow().getPathString());
        assertEquals("/included.fsh", file.resolve("included.fsh").getPathString());
    }

    @Test
    void parentAndResolveUseNormalizedAbsolutePaths() {
        final AbsolutePackPath file = AbsolutePackPath.fromAbsolutePath("/shaders/world/final.fsh");

        assertEquals("/shaders/world", file.parent().orElseThrow().getPathString());
        assertEquals("/shaders/common.fsh", file.resolve("../common.fsh").getPathString());
        assertTrue(AbsolutePackPath.fromAbsolutePath("/").parent().isEmpty());
    }
}
