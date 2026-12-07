package dev.skillpath.skillgraph.dto;

import dev.skillpath.skillgraph.Skill;

/** A skill as other responses mention it: its id and name. */
public record SkillRef(int id, String name) {

	public static SkillRef of(Skill skill) {
		return new SkillRef(skill.id(), skill.name());
	}
}
