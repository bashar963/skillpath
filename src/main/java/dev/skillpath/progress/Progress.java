package dev.skillpath.progress;

import dev.skillpath.gap.Gap;
import dev.skillpath.path.LearningPath;
import dev.skillpath.path.Step;
import dev.skillpath.skillgraph.Skill;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Where a user stands on their path: what is done, what comes next, and how the path changed
 * since they accepted it. Pure: built from the plan, the current path and the completions.
 *
 * @param done    steps marked done that are not back on the path, oldest first
 * @param changes how the current path differs from the plan: dropped, added, then resized
 */
public record Progress(Plan plan, LearningPath path, List<Completion> done, List<PathChange> changes) {

	public Progress {
		done = List.copyOf(done);
		changes = List.copyOf(changes);
	}

	/**
	 * A completion whose skill is back on the path (say the user lowered it in their profile)
	 * no longer counts as done.
	 */
	public static Progress of(Plan plan, LearningPath path, List<Completion> completions) {
		var remaining = ids(path.steps().stream().map(Step::skill).toList());
		var done = completions.stream()
				.filter(c -> !remaining.contains(c.skill().id()))
				.sorted(Comparator.comparing(Completion::completedAt))
				.toList();
		var doneIds = ids(done.stream().map(Completion::skill).toList());
		var planned = ids(plan.steps().stream().map(PlannedStep::skill).toList());

		var changes = new ArrayList<PathChange>();
		plan.steps().stream()
				.map(PlannedStep::skill)
				.filter(skill -> !remaining.contains(skill.id()) && !doneIds.contains(skill.id()))
				.map(skill -> new PathChange.Dropped(skill, dropReason(skill, path.gap())))
				.forEach(changes::add);
		path.steps().stream()
				.filter(step -> !planned.contains(step.skill().id()))
				.map(PathChange.Added::new)
				.forEach(changes::add);
		var hoursNow = path.totalHours() + done.stream()
				.filter(c -> planned.contains(c.skill().id()))
				.mapToInt(Completion::hours)
				.sum();
		if (hoursNow != plan.totalHours()) {
			changes.add(new PathChange.Resized(plan.totalHours(), hoursNow,
					Math.ceilDiv(plan.totalHours(), plan.hoursPerWeek()), Math.ceilDiv(hoursNow, plan.hoursPerWeek())));
		}
		return new Progress(plan, path, done, changes);
	}

	/** The first step still to do; every step it builds on is done or comes before it. */
	public Optional<Step> next() {
		return path.steps().stream().findFirst();
	}

	public int doneHours() {
		return done.stream().mapToInt(Completion::hours).sum();
	}

	/** Share of the estimated hours that is done, from 0 to 100. */
	public int percentDone() {
		var total = doneHours() + path.totalHours();
		return total == 0 ? 100 : doneHours() * 100 / total;
	}

	private static DropReason dropReason(Skill skill, Gap gap) {
		if (gap.covered().stream().anyMatch(c -> c.skill().id() == skill.id())) {
			return DropReason.COVERED;
		}
		if (gap.removed().stream().anyMatch(s -> s.id() == skill.id())) {
			return DropReason.REMOVED;
		}
		return DropReason.NOT_NEEDED;
	}

	private static Set<Integer> ids(List<Skill> skills) {
		return skills.stream().map(Skill::id).collect(Collectors.toUnmodifiableSet());
	}
}
