package dev.skillpath.path;

/** Who wrote a step's focus and hours. */
public enum AdviceSource {
	/** The fixed rule: 40 or 24 hours, half from beginner, and a standard sentence. */
	RULES,
	/** Claude, for this learner's profile (D14), checked against the rule's bounds. */
	LLM
}
