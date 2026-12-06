package dev.skillpath.profile;

/** One line of the profile list. */
public record ProfileSummary(long id, String name, int skillCount, Goal goal) {

	static ProfileSummary of(Profile profile) {
		return new ProfileSummary(profile.id(), profile.name(), profile.skills().size(), profile.goal());
	}
}
