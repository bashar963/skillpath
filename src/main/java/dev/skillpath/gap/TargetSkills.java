package dev.skillpath.gap;

import dev.skillpath.skillgraph.Skill;
import java.util.List;
import java.util.Map;

/**
 * The skills a goal asks for, before prerequisites are added, and how they were found.
 *
 * @param reasons why the goal needs a skill, by skill id; only an LLM source gives them
 */
public record TargetSkills(List<Skill> skills, TargetSource source, String explanation, Map<Integer, String> reasons) {

	public TargetSkills {
		skills = List.copyOf(skills);
		reasons = Map.copyOf(reasons);
	}

	public TargetSkills(List<Skill> skills, TargetSource source, String explanation) {
		this(skills, source, explanation, Map.of());
	}

	/** Why the goal needs the skill: Claude's reason, or what the deterministic source did. */
	public String reasonFor(Skill skill) {
		return reasons.getOrDefault(skill.id(), switch (source) {
			case STACK -> "It is the stack you chose.";
			case LLM -> "Claude picked it for your goal.";
			case ROLE_TEMPLATE -> "It is part of the role template your title matched.";
			case KEYWORDS -> "Your goal names it.";
			case NONE -> "You added it.";
		});
	}

	/** The same targets with a sentence put in front of the explanation, such as why the LLM was not used. */
	TargetSkills explainedAfter(String sentence) {
		return new TargetSkills(skills, source, sentence + " " + explanation, reasons);
	}
}
