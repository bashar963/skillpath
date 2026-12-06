package dev.skillpath.profile.dto;

import dev.skillpath.profile.Goal;
import dev.skillpath.profile.Profile;

/** One line of the profile list. */
public record ProfileSummary(long id, String name, int skillCount, Goal goal) {

	public static ProfileSummary of(Profile profile) {
		return new ProfileSummary(profile.id(), profile.name(), profile.skills().size(), profile.goal());
	}
}
