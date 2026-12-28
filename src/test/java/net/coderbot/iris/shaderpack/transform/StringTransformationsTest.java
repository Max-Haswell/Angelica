package net.coderbot.iris.shaderpack.transform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StringTransformationsTest {

    @Test
    void defineStaysAfterVersionWhenSourceHasNoTrailingNewline() {
        StringTransformations transformations = new StringTransformations("#version 330");
        transformations.define("TEST_DEFINE", "1");

        assertEquals("#version 330\n#define TEST_DEFINE 1\n", transformations.toString());
    }

    @Test
    void defineKeepsExistingMultilineLayout() {
        StringTransformations transformations = new StringTransformations("#version 330\r\nvoid main() {}");
        transformations.define("TEST_DEFINE", "1");

        assertEquals("#version 330\r\n#define TEST_DEFINE 1\nvoid main() {}\n", transformations.toString());
    }
}
