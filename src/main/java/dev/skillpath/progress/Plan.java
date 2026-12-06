package dev.skillpath.progress;

import dev.skillpath.path.LearningPath;
import java.time.Instant;
import java.util.List;

/**
 * The learning path the user said they would follow, kept so that a later path can be compared
 * with it. Only the steps still to do when it was accepted are in it.
 */
public record Plan(int hoursPerWeek, List<PlannedStep> steps, Instant acceptedAt) {

	public Plan {
		steps = List.copyOf(steps);
	}

	public static Plan of(LearningPath path, Instant acceptedAt) {
		var steps = path.steps().stream().map(step -> new PlannedStep(step.skill(), step.hours())).toList();
		return new Plan(path.hoursPerWeek(), steps, acceptedAt);
	}

	public int totalHours() {
		return steps.stream().mapToInt(PlannedStep::hours).sum();
	}
}
