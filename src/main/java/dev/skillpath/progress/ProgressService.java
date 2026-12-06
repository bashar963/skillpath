package dev.skillpath.progress;

import dev.skillpath.path.PathService;
import dev.skillpath.profile.ProfileService;
import dev.skillpath.skillgraph.SkillCatalog;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tracks a profile along its learning path. The path is always computed from the current gap;
 * this keeps the plan the user accepted and the steps they marked done.
 *
 * <p>Marking a step done also rates the skill intermediate in the profile, so the gap and the
 * path see it as learned. Undoing the step puts the old rating back.
 */
@Service
@Transactional
public class ProgressService {

	/** Hours per week for a plan started by marking a step done. */
	static final int DEFAULT_HOURS_PER_WEEK = 10;

	private final PathService paths;
	private final ProfileService profiles;
	private final SkillCatalog catalog;
	private final PlanRepository plans;
	private final CompletionRepository completions;
	private final Clock clock;

	public ProgressService(PathService paths, ProfileService profiles, SkillCatalog catalog, PlanRepository plans,
			CompletionRepository completions, Clock clock) {
		this.paths = paths;
		this.profiles = profiles;
		this.catalog = catalog;
		this.plans = plans;
		this.completions = completions;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public Progress progress(long profileId) {
		return progressOn(profileId, acceptedPlan(profileId));
	}

	/**
	 * Accepts the current path as the plan to follow, so it no longer counts as changed. Steps
	 * already done stay done.
	 */
	public Progress acceptPath(long profileId, int hoursPerWeek) {
		var plan = Plan.of(paths.pathFor(profileId, hoursPerWeek), clock.instant());
		plans.findById(profileId).ifPresentOrElse(entity -> entity.replace(plan),
				() -> plans.save(new PlanEntity(profileId, plan)));
		return progressOn(profileId, plan);
	}

	/** Marks a step of the current path done; starts a plan first if the user has none. */
	public Progress complete(long profileId, int skillId) {
		var skill = catalog.graph().require(skillId);
		var plan = plans.findById(profileId)
				.map(entity -> entity.toPlan(catalog.graph()))
				.orElseGet(() -> acceptPath(profileId, DEFAULT_HOURS_PER_WEEK).plan());
		var step = paths.pathFor(profileId, plan.hoursPerWeek()).steps().stream()
				.filter(s -> s.skill().id() == skillId)
				.findFirst()
				.orElseThrow(() -> new StepNotOnPathException(profileId, skillId, skill.name()));

		var completion = new CompletionEntity(profileId, skillId, step.hours(), clock.instant());
		profiles.get(profileId).skill(skillId).ifPresent(completion::rememberPrevious);
		completions.save(completion);
		profiles.putSkill(profileId, completion.learned());
		return progressOn(profileId, plan);
	}

	/**
	 * Takes back a step marked done. The profile gets its old rating of the skill back, unless the
	 * user has rated the skill again since. Undoing a step that is not done changes nothing.
	 */
	public Progress undo(long profileId, int skillId) {
		var plan = acceptedPlan(profileId);
		completions.findById(new CompletionEntity.Key(profileId, skillId)).ifPresent(completion -> {
			if (profiles.get(profileId).skill(skillId).equals(Optional.of(completion.learned()))) {
				completion.previous().ifPresentOrElse(rating -> profiles.putSkill(profileId, rating),
						() -> profiles.removeSkill(profileId, skillId));
			}
			completions.delete(completion);
		});
		return progressOn(profileId, plan);
	}

	private Plan acceptedPlan(long profileId) {
		profiles.get(profileId);
		return plans.findById(profileId)
				.map(entity -> entity.toPlan(catalog.graph()))
				.orElseThrow(() -> new NoPlanException(profileId));
	}

	private Progress progressOn(long profileId, Plan plan) {
		var graph = catalog.graph();
		var path = paths.pathFor(profileId, plan.hoursPerWeek());
		var done = completions.findByIdProfileId(profileId).stream().map(c -> c.toCompletion(graph)).toList();
		return Progress.of(plan, path, done);
	}
}
