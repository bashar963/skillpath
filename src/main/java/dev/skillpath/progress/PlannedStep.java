package dev.skillpath.progress;

import dev.skillpath.skillgraph.Skill;

/** One step of the path as it was when the user accepted it. */
public record PlannedStep(Skill skill, int hours) {
}
