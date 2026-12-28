package com.gtnewhorizons.angelica.glsm.shader;

import com.gtnewhorizons.angelica.glsm.GlslTransformUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.taumc.glsl.grammar.GLSLParser;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConstantIntsTest {

    static Stream<Arguments> logicalExpressions() {
        return Stream.of(
            Arguments.of("2 || 4", 1),
            Arguments.of("0 || 4", 1),
            Arguments.of("2 && 3", 1),
            Arguments.of("0 && 3", 0),
            Arguments.of("!2", 0),
            Arguments.of("!0", 1),
            Arguments.of("2 ^^ 0", 1),
            Arguments.of("2 ^^ 4", 0)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("logicalExpressions")
    void logicalOperatorsProduceNormalizedConstants(String expression, int expected) {
        assertEquals(Integer.valueOf(expected), evaluate(expression));
    }

    @Test
    void logicalOperatorsShortCircuitInvalidRightOperands() {
        assertEquals(Integer.valueOf(0), evaluate("0 && (1 / 0)"));
        assertEquals(Integer.valueOf(1), evaluate("1 || (1 / 0)"));
    }

    private static Integer evaluate(String expression) {
        final String source = "const int N = " + expression + ";";
        final GLSLParser.Translation_unitContext root = GlslTransformUtils.parseFullQuiet(source);
        final ShaderIndex index = new ShaderIndex(root, source);
        final GLSLParser.DeclarationContext declaration = index.globalDeclarations().get(0);
        final GLSLParser.Typeless_declarationContext declarator =
            ShaderIndex.declarators(declaration.init_declarator_list()).get(0);
        return new ConstantInts(index).value(declarator.initializer());
    }
}
