package dev.skillpath.skillgraph;

import java.util.Objects;

/**
 * Input to {@link SkillGraph}: one skill and the id of its parent, or {@code null} for a root.
 * Only the graph builder sees the nullable parent; the graph's public API answers with
 * {@link java.util.Optional} instead.
 */
record SkillDefinition(Skill skill, Integer parentId) {

	SkillDefinition {
		Objects.requireNonNull(skill, "skill");
	}

	static SkillDefinition root(Skill skill) {
		return new SkillDefinition(skill, null);
	}

	static SkillDefinition child(Skill skill, int parentId) {
		return new SkillDefinition(skill, parentId);
	}

	boolean isRoot() {
		return parentId == null;
	}
}
