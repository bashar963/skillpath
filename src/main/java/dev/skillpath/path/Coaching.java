package dev.skillpath.path;

/**
 * Who advised the path as a whole, and one sentence on it for people, such as why Claude was
 * not used.
 */
public record Coaching(AdviceSource source, String note) {

	static final Coaching RULES = new Coaching(AdviceSource.RULES, "Focus and hours come from the fixed rule.");
}
