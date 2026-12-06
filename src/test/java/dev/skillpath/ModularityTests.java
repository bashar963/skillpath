package dev.skillpath;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Each top-level package is a module (D3). This fails the build if a feature reaches into another
 * feature's internals or if two features depend on each other in a cycle.
 */
class ModularityTests {

	private final ApplicationModules modules = ApplicationModules.of(SkillpathApplication.class);

	@Test
	void featureBoundariesHold() {
		modules.verify();
	}
}
