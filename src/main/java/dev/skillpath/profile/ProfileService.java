package dev.skillpath.profile;

import dev.skillpath.profile.dto.ProfileRequest;
import dev.skillpath.profile.dto.SkillRating;
import dev.skillpath.skillgraph.SkillCatalog;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores profiles and checks that every skill they name exists in the skill graph. */
@Service
@Transactional
public class ProfileService {

	private final ProfileRepository profiles;
	private final SkillCatalog catalog;

	public ProfileService(ProfileRepository profiles, SkillCatalog catalog) {
		this.profiles = profiles;
		this.catalog = catalog;
	}

	@Transactional(readOnly = true)
	public Page<Profile> list(Pageable pageable) {
		return profiles.findAll(pageable).map(ProfileEntity::toProfile);
	}

	@Transactional(readOnly = true)
	public Profile get(long id) {
		return load(id).toProfile();
	}

	public Profile create(ProfileRequest request) {
		check(request.skills(), request.goal());
		var entity = new ProfileEntity(request.name(), request.yearsOfExperience(), request.skills(), request.goal());
		return profiles.save(entity).toProfile();
	}

	public Profile replace(long id, ProfileRequest request) {
		var entity = load(id);
		check(request.skills(), request.goal());
		entity.update(request.name(), request.yearsOfExperience(), request.skills(), request.goal());
		return entity.toProfile();
	}

	/** Adds the skill to the profile, or changes its level and years if it is already there. */
	public Profile rateSkill(long id, int skillId, SkillRating rating) {
		return putSkill(id, new ProfileSkill(skillId, rating.level(), rating.years()));
	}

	/** Adds the skill to the profile, or replaces its level and years if it is already there. */
	public Profile putSkill(long id, ProfileSkill skill) {
		var entity = load(id);
		catalog.graph().require(skill.skillId());
		entity.putSkill(skill);
		return entity.toProfile();
	}

	/** Removes the skill from the profile; removing a skill it does not have changes nothing. */
	public Profile removeSkill(long id, int skillId) {
		var entity = load(id);
		entity.removeSkill(skillId);
		return entity.toProfile();
	}

	public Profile changeGoal(long id, Goal goal) {
		var entity = load(id);
		check(List.of(), goal);
		entity.changeGoal(goal);
		return entity.toProfile();
	}

	private ProfileEntity load(long id) {
		return profiles.findById(id).orElseThrow(() -> new UnknownProfileException(id));
	}

	private void check(List<ProfileSkill> skills, Goal goal) {
		var errors = new ArrayList<String>();
		var graph = catalog.graph();
		skills.stream()
				.map(ProfileSkill::skillId)
				.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
				.forEach((skillId, count) -> {
					if (count > 1) {
						errors.add("skill %d is listed %d times".formatted(skillId, count));
					}
				});
		Stream.concat(skills.stream().map(ProfileSkill::skillId), goalSkill(goal))
				.distinct()
				.filter(skillId -> graph.find(skillId).isEmpty())
				.forEach(skillId -> errors.add("unknown skill id " + skillId));
		if (!errors.isEmpty()) {
			errors.sort(Comparator.naturalOrder());
			throw new InvalidProfileException(errors);
		}
	}

	private static Stream<Integer> goalSkill(Goal goal) {
		return switch (goal) {
			case Goal.Stack(var skillId) -> Stream.of(skillId);
			case Goal.Role _, Goal.Project _ -> Stream.empty();
		};
	}
}
