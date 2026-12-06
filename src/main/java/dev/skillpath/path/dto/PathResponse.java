package dev.skillpath.path.dto;

import dev.skillpath.gap.GapKind;
import dev.skillpath.gap.GapReason;
import dev.skillpath.gap.TargetSource;
import dev.skillpath.path.AdviceSource;
import dev.skillpath.path.Coaching;
import dev.skillpath.path.LearningPath;
import dev.skillpath.path.Step;
import dev.skillpath.profile.Goal;
import dev.skillpath.skillgraph.Skill;
import java.util.List;

/**
 * A learning path as the API shows it.
 *
 * @param summary  one sentence on size and duration, for people
 * @param source   which source chose the goal's target skills (see the gap)
 * @param coaching who advised the focus and hours, and why Claude did not if it did not
 */
public record PathResponse(long profileId, Goal goal, TargetSource source, Coaching coaching, String summary,
		int hoursPerWeek, int totalHours, int weeks, List<StepView> steps) {

	public record SkillRef(int id, String name) {

		static SkillRef of(Skill skill) {
			return new SkillRef(skill.id(), skill.name());
		}
	}

	/** One step; {@code ruleHours} is the fixed rule's estimate, for comparison when Claude changed {@code hours}. */
	public record StepView(int number, SkillRef skill, GapKind kind, GapReason reason, List<SkillRef> buildsOn,
			int hours, int ruleHours, int startWeek, int endWeek, String focus, AdviceSource advisedBy) {

		public StepView {
			buildsOn = List.copyOf(buildsOn);
		}

		static StepView of(Step step) {
			return new StepView(step.number(), SkillRef.of(step.skill()), step.kind(), step.reason(),
					step.buildsOn().stream().map(SkillRef::of).toList(), step.hours(), step.ruleHours(), step.startWeek(),
					step.endWeek(), step.focus(), step.advisedBy());
		}
	}

	public PathResponse {
		steps = List.copyOf(steps);
	}

	public static PathResponse of(long profileId, LearningPath path) {
		return new PathResponse(profileId, path.gap().goal(), path.gap().targets().source(), path.coaching(), summary(path),
				path.hoursPerWeek(), path.totalHours(), path.weeks(), path.steps().stream().map(StepView::of).toList());
	}

	private static String summary(LearningPath path) {
		if (path.steps().isEmpty()) {
			return "Nothing to learn: the profile already covers this goal.";
		}
		return "%d steps, about %d hours: %d weeks at %d hours a week.".formatted(
				path.steps().size(), path.totalHours(), path.weeks(), path.hoursPerWeek());
	}
}
