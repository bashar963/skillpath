package dev.skillpath.skillgraph;

/**
 * A node of the skill graph. Where it sits in the graph (its parent, its children) is
 * owned by {@link SkillGraph}, so a {@code Skill} is a plain value with no nullable parts.
 */
public record Skill(int id, String name, SkillOrigin origin) {
}
