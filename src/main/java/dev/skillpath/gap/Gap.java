package dev.skillpath.gap;

import dev.skillpath.profile.Goal;
import dev.skillpath.profile.Proficiency;
import dev.skillpath.profile.Profile;
import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The skills a profile is missing for its goal. Pure: computed from the profile, the target
 * skills, the user's adjustments and the graph, with no I/O.
 *
 * @param goal     the profile's goal the gap was computed for
 * @param missing  skills still to learn, prerequisites before what builds on them
 * @param covered  skills the goal needs that the profile already has at intermediate or above
 * @param removed  skills the user took out of the gap
 */
public record Gap(Goal goal, TargetSkills targets, List<MissingSkill> missing, List<CoveredSkill> covered, List<Skill> removed) {

	/** A skill counts as known from this level up; a beginner still has it to learn. */
	public static final Proficiency KNOWN_FROM = Proficiency.INTERMEDIATE;

	private static final Comparator<Skill> BY_NAME = Comparator.comparing(Skill::name, String.CASE_INSENSITIVE_ORDER);

	public record MissingSkill(Skill skill, GapKind kind, GapReason reason) {
	}

	public record CoveredSkill(Skill skill, Proficiency level) {
	}

	public Gap {
		missing = List.copyOf(missing);
		covered = List.copyOf(covered);
		removed = List.copyOf(removed);
	}

	public static Gap of(Profile profile, TargetSkills targets, GapAdjustments adjustments, SkillGraph graph) {
		var needed = new LinkedHashMap<Integer, GapKind>();
		targets.skills().forEach(skill -> need(needed, graph, skill.id(), GapKind.TARGET));
		adjustments.added().stream().sorted().forEach(skillId -> need(needed, graph, skillId, GapKind.ADDED));

		var missing = new ArrayList<MissingSkill>();
		var covered = new ArrayList<CoveredSkill>();
		needed.forEach((skillId, kind) -> {
			if (adjustments.removed().contains(skillId)) {
				return;
			}
			var skill = graph.require(skillId);
			var held = profile.skill(skillId);
			if (held.isEmpty()) {
				missing.add(new MissingSkill(skill, kind, GapReason.NOT_IN_PROFILE));
			}
			else if (held.get().level().compareTo(KNOWN_FROM) < 0) {
				missing.add(new MissingSkill(skill, kind, GapReason.BEGINNER_ONLY));
			}
			else {
				covered.add(new CoveredSkill(skill, held.get().level()));
			}
		});
		missing.sort(Comparator.comparingInt((MissingSkill m) -> graph.prerequisitesOf(m.skill().id()).size())
				.thenComparing(MissingSkill::skill, BY_NAME));
		covered.sort(Comparator.comparing(CoveredSkill::skill, BY_NAME));
		var removed = adjustments.removed().stream().map(graph::require).sorted(BY_NAME).toList();
		return new Gap(profile.goal(), targets, missing, covered, removed);
	}

	/** Adds the skill and its prerequisites; a skill keeps the strongest reason it was needed for. */
	private static void need(Map<Integer, GapKind> needed, SkillGraph graph, int skillId, GapKind kind) {
		graph.prerequisitesOf(skillId).forEach(p -> needed.putIfAbsent(p.id(), GapKind.PREREQUISITE));
		needed.merge(skillId, kind, (old, now) -> old.compareTo(now) <= 0 ? old : now);
	}
}
