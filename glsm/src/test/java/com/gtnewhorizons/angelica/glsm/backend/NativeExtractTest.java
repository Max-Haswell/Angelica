package com.gtnewhorizons.angelica.glsm.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NativeExtractTest {

    @TempDir
    Path dir;

    @Test
    void replacesAnExistingNativeFile() throws IOException {
        Path target = dir.resolve("native.bin");
        Files.writeString(target, "old");

        NativeExtract.extractIfChanged(NativeExtractTest.class, "/native-extract-test.txt", target.toFile());

        assertEquals("new native payload", Files.readString(target));
    }
}
