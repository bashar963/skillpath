package dev.skillpath.progress;

/** Why a step of the accepted plan is no longer on the path, other than being done. */
public enum DropReason {
	/** The profile now has the skill at intermediate or above. */
	COVERED,
	/** The user took the skill out of the gap. */
	REMOVED,
	/** The goal no longer asks for the skill. */
	NOT_NEEDED
}
