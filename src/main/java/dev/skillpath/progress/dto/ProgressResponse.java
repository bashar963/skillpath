package dev.skillpath.progress.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.skillpath.path.Step;
import dev.skillpath.progress.Completion;
import dev.skillpath.progress.DropReason;
import dev.skillpath.progress.PathChange;
import dev.skillpath.progress.Progress;
import dev.skillpath.skillgraph.Skill;
import java.time.Instant;
import java.util.List;

/**
 * Progress as the API shows it.
 *
 * @param summary    one sentence on what is done and what comes next, for people
 * @param remaining  steps still to do; the first is the next one
 * @param changes    how the path differs from the plan accepted at {@code planAcceptedAt}
 */
public record ProgressResponse(long profileId, String summary, int hoursPerWeek, Instant planAcceptedAt,
		int stepsDone, int stepsLeft, int percentDone, List<DoneView> done, List<StepView> remaining,
		List<ChangeView> changes) {

	public record SkillRef(int id, String name) {

		static SkillRef of(Skill skill) {
			return new SkillRef(skill.id(), skill.name());
		}
	}

	public record DoneView(SkillRef skill, int hours, Instant completedAt) {

		static DoneView of(Completion completion) {
			return new DoneView(SkillRef.of(completion.skill()), completion.hours(), completion.completedAt());
		}
	}

	public record StepView(int number, SkillRef skill, int hours, int startWeek, int endWeek, String focus) {

		static StepView of(Step step) {
			return new StepView(step.number(), SkillRef.of(step.skill()), step.hours(), step.startWeek(),
					step.endWeek(), step.focus());
		}
	}

	@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
	@JsonSubTypes({
			@JsonSubTypes.Type(value = ChangeView.Added.class, name = "added"),
			@JsonSubTypes.Type(value = ChangeView.Dropped.class, name = "dropped"),
			@JsonSubTypes.Type(value = ChangeView.Resized.class, name = "resized") })
	public sealed interface ChangeView {

		String message();

		record Added(SkillRef skill, int step, String message) implements ChangeView {
		}

		record Dropped(SkillRef skill, DropReason reason, String message) implements ChangeView {
		}

		record Resized(int plannedHours, int hours, int plannedWeeks, int weeks, String message)
				implements ChangeView {
		}

		static ChangeView of(PathChange change) {
			return switch (change) {
				case PathChange.Added(var step) -> new Added(SkillRef.of(step.skill()), step.number(), change.message());
				case PathChange.Dropped(var skill, var reason) -> new Dropped(SkillRef.of(skill), reason, change.message());
				case PathChange.Resized(var plannedHours, var hours, var plannedWeeks, var weeks) ->
						new Resized(plannedHours, hours, plannedWeeks, weeks, change.message());
			};
		}
	}

	public ProgressResponse {
		done = List.copyOf(done);
		remaining = List.copyOf(remaining);
		changes = List.copyOf(changes);
	}

	public static ProgressResponse of(long profileId, Progress progress) {
		var plan = progress.plan();
		return new ProgressResponse(profileId, summary(progress), plan.hoursPerWeek(), plan.acceptedAt(),
				progress.done().size(), progress.path().steps().size(), progress.percentDone(),
				progress.done().stream().map(DoneView::of).toList(),
				progress.path().steps().stream().map(StepView::of).toList(),
				progress.changes().stream().map(ChangeView::of).toList());
	}

	private static String summary(Progress progress) {
		var status = progress.next()
				.map(next -> "%d of %d steps done (%d%% of the hours). Next: %s, weeks %d to %d.".formatted(
						progress.done().size(), progress.done().size() + progress.path().steps().size(),
						progress.percentDone(), next.skill().name(), next.startWeek(), next.endWeek()))
				.orElse("All steps done: the profile covers the goal.");
		var changes = progress.changes().size();
		return changes == 0 ? status
				: status + " The path changed since you accepted it (%d change%s).".formatted(changes,
						changes == 1 ? "" : "s");
	}
}
