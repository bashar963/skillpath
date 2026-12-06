package dev.skillpath.skillgraph;

/** Where a skill comes from. */
public enum SkillOrigin {
	/** Shipped with the challenge in {@code skills.json}. Read-only. */
	CATALOG,
	/** Added by a user at runtime and stored in the database. */
	CUSTOM
}
