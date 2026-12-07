package dev.skillpath.gap;

import dev.skillpath.gap.GapAdjustmentEntity.Action;
import dev.skillpath.profile.ProfileService;
import dev.skillpath.skillgraph.SkillCatalog;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Gap analysis for a profile: resolves its goal into target skills (with Claude where it can,
 * see {@link GoalInterpreter}), applies the user's own additions and removals, and compares
 * the result with the profile's skills.
 *
 * <p>No method holds a transaction: reading the goal can wait on Claude, and a database
 * connection must not wait with it. Each repository call runs in a short transaction of its own.
 */
@Service
public class GapService {

	private final ProfileService profiles;
	private final SkillCatalog catalog;
	private final GoalInterpreter interpreter;
	private final GapAdjustmentRepository adjustments;

	public GapService(ProfileService profiles, SkillCatalog catalog, GoalInterpreter interpreter,
			GapAdjustmentRepository adjustments) {
		this.profiles = profiles;
		this.catalog = catalog;
		this.interpreter = interpreter;
		this.adjustments = adjustments;
	}

	public Gap analyse(long profileId) {
		var profile = profiles.get(profileId);
		var graph = catalog.graph();
		return Gap.of(profile, interpreter.targetsFor(profile.goal(), graph), adjustmentsOf(profileId), graph);
	}

	/** Puts a skill (and its prerequisites) into the gap, even if the goal does not ask for it. */
	public Gap addSkill(long profileId, int skillId) {
		return adjust(profileId, skillId, Action.ADD);
	}

	/** Takes a skill out of the gap, for example one the user does not want to learn. */
	public Gap removeSkill(long profileId, int skillId) {
		return adjust(profileId, skillId, Action.REMOVE);
	}

	/** Forgets Claude's reading of the profile's goal, so this analysis asks Claude again. */
	public Gap reinterpretGoal(long profileId) {
		interpreter.forget(profiles.get(profileId).goal());
		return analyse(profileId);
	}

	/** Forgets every addition and removal, so the gap follows the goal alone again. */
	public Gap resetAdjustments(long profileId) {
		profiles.get(profileId);
		adjustments.deleteByIdProfileId(profileId);
		return analyse(profileId);
	}

	private Gap adjust(long profileId, int skillId, Action action) {
		profiles.get(profileId);
		catalog.graph().require(skillId);
		adjustments.save(new GapAdjustmentEntity(profileId, skillId, action));
		return analyse(profileId);
	}

	private GapAdjustments adjustmentsOf(long profileId) {
		var byAction = adjustments.findByIdProfileId(profileId).stream()
				.collect(Collectors.groupingBy(GapAdjustmentEntity::action,
						Collectors.mapping(GapAdjustmentEntity::skillId, Collectors.toSet())));
		return new GapAdjustments(byAction.getOrDefault(Action.ADD, Set.of()),
				byAction.getOrDefault(Action.REMOVE, Set.of()));
	}
}
