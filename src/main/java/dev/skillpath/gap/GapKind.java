package dev.skillpath.gap;

/** Why a skill is part of the gap. */
public enum GapKind {
	/** The goal asks for it. */
	TARGET,
	/** The user added it to the gap by hand. */
	ADDED,
	/** A target or added skill builds on it. */
	PREREQUISITE
}
