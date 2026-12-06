package dev.skillpath.path;

import dev.skillpath.gap.GapService;
import dev.skillpath.skillgraph.SkillCatalog;
import org.springframework.stereotype.Service;

/** Builds a profile's learning path from its current gap, so the path always follows the gap. */
@Service
public class PathService {

	private final GapService gaps;
	private final SkillCatalog catalog;

	public PathService(GapService gaps, SkillCatalog catalog) {
		this.gaps = gaps;
		this.catalog = catalog;
	}

	public LearningPath pathFor(long profileId, int hoursPerWeek) {
		return LearningPath.of(gaps.analyse(profileId), catalog.graph(), hoursPerWeek);
	}
}
