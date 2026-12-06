package dev.skillpath.gap;

import java.util.Set;

/** The user's own changes to a gap: skills added to it and skills removed from it. */
public record GapAdjustments(Set<Integer> added, Set<Integer> removed) {

	public static final GapAdjustments NONE = new GapAdjustments(Set.of(), Set.of());

	public GapAdjustments {
		added = Set.copyOf(added);
		removed = Set.copyOf(removed);
	}
}
