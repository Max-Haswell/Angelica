package net.coderbot.iris.shaderpack.include;

import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileNodeTest {

    @Test
    void rootLevelIncludeResolvesFromRoot() {
        final FileNode node = new FileNode(
            AbsolutePackPath.fromAbsolutePath("/final.fsh"),
            ImmutableList.of("#include \"included.fsh\""));

        assertEquals("/included.fsh", node.getIncludes().get(0).getPathString());
    }

    @Test
    void includesInsideBlockCommentsAreIgnored() {
        final FileNode node = new FileNode(
            AbsolutePackPath.fromAbsolutePath("/final.fsh"),
            ImmutableList.of("/*", "#include \"missing.fsh\"", "*/", "#include \"real.fsh\""));

        assertEquals(1, node.getIncludes().size());
        assertEquals("/real.fsh", node.getIncludes().get(3).getPathString());
    }

    @Test
    void commentMarkersInsideQuotedIncludePathsArePreserved() {
        final FileNode node = new FileNode(
            AbsolutePackPath.fromAbsolutePath("/final.fsh"),
            ImmutableList.of("#include \"folder//file.fsh\""));

        assertEquals("/folder/file.fsh", node.getIncludes().get(0).getPathString());
    }

    @Test
    void malformedIncludeLinesAreNotParsedAsPaths() {
        final FileNode node = new FileNode(
            AbsolutePackPath.fromAbsolutePath("/final.fsh"),
            ImmutableList.of("#include", "#include ", "#include \"broken", "#include broken\"", "#include\"quoted\""));

        assertTrue(node.getIncludes().isEmpty());
    }
}
