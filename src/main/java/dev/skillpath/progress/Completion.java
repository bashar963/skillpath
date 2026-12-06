package dev.skillpath.progress;

import dev.skillpath.skillgraph.Skill;
import java.time.Instant;

/** A step the user marked done, with the hours it was estimated at then. */
public record Completion(Skill skill, int hours, Instant completedAt) {
}
