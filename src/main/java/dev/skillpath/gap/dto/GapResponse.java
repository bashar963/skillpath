package dev.skillpath.gap.dto;

import dev.skillpath.gap.Gap;
import dev.skillpath.gap.GapKind;
import dev.skillpath.gap.GapReason;
import dev.skillpath.gap.TargetSource;
import dev.skillpath.profile.Goal;
import dev.skillpath.profile.Proficiency;
import dev.skillpath.skillgraph.Skill;
import java.util.List;

/**
 * A profile's gap as the API shows it.
 *
 * @param targets what the goal asks for, and which source decided that
 * @param missing skills to learn, prerequisites first
 * @param covered skills the goal needs that the profile already has
 * @param removed skills the user took out of the gap
 */
public record GapResponse(long profileId, Goal goal, Targets targets, List<MissingSkill> missing,
		List<CoveredSkill> covered, List<SkillRef> removed) {

	public record Targets(TargetSource source, String explanation, List<TargetRef> skills) {

		public Targets {
			skills = List.copyOf(skills);
		}
	}

	/** A target skill and why the goal needs it. */
	public record TargetRef(int id, String name, String reason) {
	}

	public record SkillRef(int id, String name) {

		static SkillRef of(Skill skill) {
			return new SkillRef(skill.id(), skill.name());
		}
	}

	public record MissingSkill(int id, String name, GapKind kind, GapReason reason) {
	}

	public record CoveredSkill(int id, String name, Proficiency level) {
	}

	public GapResponse {
		missing = List.copyOf(missing);
		covered = List.copyOf(covered);
		removed = List.copyOf(removed);
	}

	public static GapResponse of(long profileId, Gap gap) {
		var targets = gap.targets();
		return new GapResponse(profileId, gap.goal(),
				new Targets(targets.source(), targets.explanation(), targets.skills().stream()
						.map(s -> new TargetRef(s.id(), s.name(), targets.reasonFor(s))).toList()),
				gap.missing().stream()
						.map(m -> new MissingSkill(m.skill().id(), m.skill().name(), m.kind(), m.reason()))
						.toList(),
				gap.covered().stream()
						.map(c -> new CoveredSkill(c.skill().id(), c.skill().name(), c.level()))
						.toList(),
				gap.removed().stream().map(SkillRef::of).toList());
	}
}
