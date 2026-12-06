package dev.skillpath.gap;

import dev.skillpath.skillgraph.Skill;
import java.util.List;

/** The skills a goal asks for, before prerequisites are added, and how they were found. */
public record TargetSkills(List<Skill> skills, TargetSource source, String explanation) {

	public TargetSkills {
		skills = List.copyOf(skills);
	}
}
