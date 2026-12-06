package dev.skillpath.path;

import dev.skillpath.gap.GapKind;
import dev.skillpath.gap.GapReason;
import dev.skillpath.skillgraph.Skill;
import java.util.List;

/**
 * One step of a learning path: one skill to learn or deepen.
 *
 * @param number     position in the path, from 1
 * @param buildsOn   earlier steps of this path that this one needs, by skill
 * @param hours      estimated study time
 * @param ruleHours  the fixed rule's estimate, kept for comparison when Claude changed {@code hours}
 * @param startWeek  first week of study for this step, from 1
 * @param endWeek    last week of study for this step
 * @param focus      what to do in this step, in one or two sentences
 * @param advisedBy  who wrote {@code focus} and {@code hours}
 */
public record Step(int number, Skill skill, GapKind kind, GapReason reason, List<Skill> buildsOn, int hours,
		int ruleHours, int startWeek, int endWeek, String focus, AdviceSource advisedBy) {

	public Step {
		buildsOn = List.copyOf(buildsOn);
	}

	/** The same step with Claude's focus and hours; the weeks are set again by the path. */
	Step advised(Advice advice) {
		return new Step(number, skill, kind, reason, buildsOn, advice.hours(), ruleHours, startWeek, endWeek,
				advice.focus(), AdviceSource.LLM);
	}

	Step scheduled(int startWeek, int endWeek) {
		return new Step(number, skill, kind, reason, buildsOn, hours, ruleHours, startWeek, endWeek, focus, advisedBy);
	}
}
