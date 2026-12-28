package net.coderbot.iris.shaderpack.option;

import net.coderbot.iris.shaderpack.include.AbsolutePackPath;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProfileSetTest {

	@Test
	void sharedDependencyIsNotMistakenForCycle() {
		Map<String, List<String>> tree = Map.of(
			"first", List.of("profile.shared", "program.enabled"),
			"second", List.of("profile.shared"),
			"shared", List.of("program.enabled")
		);

		ProfileSet profiles = ProfileSet.fromTree(tree, options());

		assertEquals(3, profiles.size());
	}

	@Test
	void nestedSharedDependencyIsNotMistakenForCycle() {
		Map<String, List<String>> tree = Map.of(
			"root", List.of("profile.left", "profile.right"),
			"left", List.of("profile.shared"),
			"right", List.of("profile.shared"),
			"shared", List.of("program.enabled")
		);

		ProfileSet profiles = ProfileSet.fromTree(tree, options());

		assertEquals(4, profiles.size());
	}

	@Test
	void actualDependencyCycleIsStillRejected() {
		Map<String, List<String>> tree = Map.of(
			"first", List.of("profile.second"),
			"second", List.of("profile.first")
		);

		assertThrows(IllegalArgumentException.class, () -> ProfileSet.fromTree(tree, options()));
	}

	private static OptionSet options() {
		OptionSet.Builder builder = OptionSet.builder();
		builder.addBooleanOption(new OptionLocation(AbsolutePackPath.fromAbsolutePath("/final.fsh"), 0),
			new BooleanOption(OptionType.DEFINE, "program.enabled", null, true));
		return builder.build();
	}
}
