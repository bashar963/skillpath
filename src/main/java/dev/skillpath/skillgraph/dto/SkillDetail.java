package dev.skillpath.skillgraph.dto;

import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import dev.skillpath.skillgraph.SkillOrigin;
import java.util.List;

/**
 * One skill with its place in the graph.
 *
 * @param prerequisites the chain of parents, root first; the last one is the direct parent
 * @param children      skills that build on this one
 */
public record SkillDetail(int id, String name, SkillOrigin origin, List<Skill> prerequisites, List<Skill> children) {

	public SkillDetail {
		prerequisites = List.copyOf(prerequisites);
		children = List.copyOf(children);
	}

	public static SkillDetail of(SkillGraph graph, Skill skill) {
		return new SkillDetail(skill.id(), skill.name(), skill.origin(),
				graph.prerequisitesOf(skill.id()), graph.childrenOf(skill.id()));
	}
}
