package dev.skillpath.progress;

import dev.skillpath.path.Step;
import dev.skillpath.skillgraph.Skill;

/** One way the current path differs from the plan the user accepted. */
public sealed interface PathChange {

	/** A step that is on the path now but was not in the plan. */
	record Added(Step step) implements PathChange {
	}

	/** A step of the plan that is no longer on the path and was not marked done. */
	record Dropped(Skill skill, DropReason reason) implements PathChange {
	}

	/** The total effort changed, counting steps done since the plan was accepted. */
	record Resized(int plannedHours, int hours, int plannedWeeks, int weeks) implements PathChange {
	}

	/** One sentence for people. */
	default String message() {
		return switch (this) {
			case Added(var step) -> "%s was added as step %d (weeks %d to %d): %s.".formatted(step.skill().name(),
					step.number(), step.startWeek(), step.endWeek(), switch (step.kind()) {
						case TARGET -> "your goal now needs it";
						case ADDED -> "you added it to your gap";
						case PREREQUISITE -> "a new step builds on it";
					});
			case Dropped(var skill, var reason) -> "%s was dropped: %s.".formatted(skill.name(), switch (reason) {
				case COVERED -> "your profile now has it at intermediate or above";
				case REMOVED -> "you removed it from your gap";
				case NOT_NEEDED -> "your goal no longer needs it";
			});
			case Resized(var plannedHours, var hours, var plannedWeeks, var weeks) ->
					"The path is now about %d hours (%d weeks) instead of %d hours (%d weeks).".formatted(hours, weeks,
							plannedHours, plannedWeeks);
		};
	}
}
