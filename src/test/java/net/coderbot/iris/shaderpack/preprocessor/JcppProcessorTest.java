package net.coderbot.iris.shaderpack.preprocessor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JcppProcessorTest {

    @Test
    void directiveLikeTextInCommentsIsNotReplaced() {
        String source = String.join("\n",
            "#version 330",
            "// #version 450",
            "/*",
            "#extension GL_EXT_test : enable",
            "*/",
            "void main() {}");

        String output = JcppProcessor.glslPreprocessSource(source, List.of());

        assertFalse(output.contains("IRIS_JCPP"), output);
        assertTrue(output.contains("#version 330"), output);
        assertTrue(output.contains("// #version 450"), output);
        assertTrue(output.contains("#extension GL_EXT_test : enable"), output);
    }
}
