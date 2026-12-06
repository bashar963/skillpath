package dev.skillpath.gap;

/** What turned the goal into target skills. Shown in every gap so users know what to trust. */
public enum TargetSource {
	/** A stack goal names its skill directly. */
	STACK,
	/** Claude read the role or project and picked skills from the catalog (D14). */
	LLM,
	/** The role title matched a built-in role template. */
	ROLE_TEMPLATE,
	/** Skill names found in the role title or project description. */
	KEYWORDS,
	/** Nothing matched; the user can add target skills by hand. */
	NONE
}
