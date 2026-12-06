package dev.skillpath.path;

import dev.skillpath.gap.GapKind;
import dev.skillpath.gap.GapReason;
import dev.skillpath.skillgraph.Skill;
import java.util.List;

/**
 * One step of a learning path: one skill to learn or deepen.
 *
 * @param number    position in the path, from 1
 * @param buildsOn  earlier steps of this path that this one needs, by skill
 * @param hours     estimated study time
 * @param startWeek first week of study for this step, from 1
 * @param endWeek   last week of study for this step
 * @param focus     what to do in this step, in one sentence
 */
public record Step(int number, Skill skill, GapKind kind, GapReason reason, List<Skill> buildsOn, int hours,
		int startWeek, int endWeek, String focus) {

	public Step {
		buildsOn = List.copyOf(buildsOn);
	}
}
