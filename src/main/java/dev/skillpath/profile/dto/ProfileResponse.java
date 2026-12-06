package dev.skillpath.profile.dto;

import dev.skillpath.profile.Goal;
import dev.skillpath.profile.Proficiency;
import dev.skillpath.profile.Profile;
import dev.skillpath.skillgraph.SkillGraph;
import java.util.Comparator;
import java.util.List;

/** A profile as the API shows it: skill ids come with their names, sorted by name. */
public record ProfileResponse(long id, String name, int yearsOfExperience, List<RatedSkill> skills, Goal goal) {

	public record RatedSkill(int skillId, String name, Proficiency level, int years) {
	}

	public ProfileResponse {
		skills = List.copyOf(skills);
	}

	public static ProfileResponse of(Profile profile, SkillGraph graph) {
		var skills = profile.skills().stream()
				.map(s -> new RatedSkill(s.skillId(), graph.require(s.skillId()).name(), s.level(), s.years()))
				.sorted(Comparator.comparing(RatedSkill::name, String.CASE_INSENSITIVE_ORDER))
				.toList();
		return new ProfileResponse(profile.id(), profile.name(), profile.yearsOfExperience(), skills, profile.goal());
	}
}
