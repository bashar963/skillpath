package dev.skillpath.path;

import dev.skillpath.gap.GapService;
import dev.skillpath.profile.ProfileService;
import dev.skillpath.skillgraph.SkillCatalog;
import org.springframework.stereotype.Service;

/**
 * Builds a profile's learning path from its current gap, so the path always follows the gap,
 * then lets {@link PathCoach Claude} advise its steps for this learner.
 */
@Service
public class PathService {

	private final GapService gaps;
	private final ProfileService profiles;
	private final SkillCatalog catalog;
	private final PathCoach coach;

	public PathService(GapService gaps, ProfileService profiles, SkillCatalog catalog, PathCoach coach) {
		this.gaps = gaps;
		this.profiles = profiles;
		this.catalog = catalog;
		this.coach = coach;
	}

	public LearningPath pathFor(long profileId, int hoursPerWeek) {
		var graph = catalog.graph();
		var path = LearningPath.of(gaps.analyse(profileId), graph, hoursPerWeek);
		return coach.coach(profiles.get(profileId), path, graph);
	}

	/** Forgets Claude's advice for the profile and builds the path again, asking Claude anew. */
	public LearningPath readvise(long profileId, int hoursPerWeek) {
		profiles.get(profileId);
		coach.forget(profileId);
		return pathFor(profileId, hoursPerWeek);
	}
}
