package dev.skillpath.profile;

import java.util.List;
import java.util.Optional;

/** A user's skills, overall experience and goal. The read model other features use. */
public record Profile(long id, String name, int yearsOfExperience, List<ProfileSkill> skills, Goal goal) {

	public Profile {
		skills = List.copyOf(skills);
	}

	public Optional<ProfileSkill> skill(int skillId) {
		return skills.stream().filter(s -> s.skillId() == skillId).findFirst();
	}
}
