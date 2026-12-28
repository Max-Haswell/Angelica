package net.coderbot.iris.shaderpack.include;

import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncludeGraphTest {

    @TempDir
    Path root;

    @Test
    void nonTrivialCycleIsReportedWithoutInvalidLineLookup() throws IOException {
        Files.writeString(root.resolve("a.fsh"), "#include \"b.fsh\"\n");
        Files.writeString(root.resolve("b.fsh"), "#include \"a.fsh\"\n");

        final IllegalStateException error = assertThrows(IllegalStateException.class,
            () -> new IncludeGraph(root, ImmutableList.of(AbsolutePackPath.fromAbsolutePath("/a.fsh"))));

        assertTrue(error.getMessage().contains("Cycle detected"), error.getMessage());
    }
}
