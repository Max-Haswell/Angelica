package net.coderbot.iris.shaderpack.include;

import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncludeGraphTest {

    @TempDir
    Path root;

    @Test
    void duplicateStartingPathsAreProcessedOnce() throws IOException {
        final AbsolutePackPath source = AbsolutePackPath.fromAbsolutePath("/final.fsh");
        Files.writeString(root.resolve("final.fsh"), "void main() {}\n");

        final IncludeGraph graph = new IncludeGraph(root, ImmutableList.of(source, source));

        assertEquals(1, graph.getNodes().size());
    }

    @Test
    void missingIncludeFromSelfIncludingFileIsReported() throws IOException {
        final AbsolutePackPath source = AbsolutePackPath.fromAbsolutePath("/final.fsh");
        final AbsolutePackPath missing = AbsolutePackPath.fromAbsolutePath("/missing.fsh");
        Files.writeString(root.resolve("final.fsh"), "#include \"missing.fsh\"\n#include \"final.fsh\"\n");

        final IncludeGraph graph = new IncludeGraph(root, ImmutableList.of(source));

        assertTrue(graph.getFailures().containsKey(missing));
        assertTrue(graph.getFailures().containsKey(source));
    }

    @Test
    void nonTrivialCycleIsReportedWithoutInvalidLineLookup() throws IOException {
        Files.writeString(root.resolve("a.fsh"), "#include \"b.fsh\"\n");
        Files.writeString(root.resolve("b.fsh"), "#include \"a.fsh\"\n");

        final IllegalStateException error = assertThrows(IllegalStateException.class,
            () -> new IncludeGraph(root, ImmutableList.of(AbsolutePackPath.fromAbsolutePath("/a.fsh"))));

        assertTrue(error.getMessage().contains("Cycle detected"), error.getMessage());
    }
}
