package com.gtnewhorizons.angelica.arch;

import com.gtnewhorizons.angelica.arch.ArchScan.Dir;
import com.gtnewhorizons.angelica.arch.ArchScan.ScannedClass;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OptionalDhApiBoundaryTest {
    private static final String DH_API_PACKAGE = "com.seibel.distanthorizons.";
    private static final String DH_COMPAT_PACKAGE = "net.coderbot.iris.compat.dh.";

    @Test
    void optionalDhApiIsConfinedToTheDhCompatPackage() {
        final List<String> violations = new ArrayList<>();
        int scanned = 0;

        for (Dir dir : new Dir[] {Dir.MAIN, Dir.MIXIN}) {
            for (ScannedClass origin : ArchScan.in(dir)) {
                if (origin.name().startsWith(DH_COMPAT_PACKAGE)) continue;
                scanned++;
                for (String reference : origin.references()) {
                    if (reference.startsWith(DH_API_PACKAGE)) {
                        violations.add(origin.name() + " -> " + reference);
                    }
                }
            }
        }

        assertTrue(scanned > 0, "no classes were scanned");
        assertTrue(violations.isEmpty(),
            "DH API types must only be referenced by the DH-only compatibility package:\n"
                + String.join("\n", violations));
    }
}
