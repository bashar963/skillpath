package dev.skillpath.progress;

import dev.skillpath.gap.Gap;
import dev.skillpath.profile.Proficiency;
import dev.skillpath.profile.ProfileSkill;
import dev.skillpath.skillgraph.SkillGraph;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Optional;

/**
 * A step marked done, with the profile's rating of the skill from before, so that undoing the
 * step can put the rating back.
 */
@Entity
@Table(name = "progress_completion")
class CompletionEntity {

	@Embeddable
	record Key(@Column(name = "profile_id") long profileId, @Column(name = "skill_id") int skillId) {
	}

	@EmbeddedId
	private Key id;

	@Column(nullable = false)
	private int hours;

	@Column(name = "completed_at", nullable = false)
	private Instant completedAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_level", length = 20)
	private Proficiency previousLevel;

	@Column(name = "previous_years")
	private Integer previousYears;

	protected CompletionEntity() {
		// for JPA
	}

	CompletionEntity(long profileId, int skillId, int hours, Instant completedAt) {
		this.id = new Key(profileId, skillId);
		this.hours = hours;
		this.completedAt = completedAt;
	}

	/** Keeps the profile's rating of the skill from before the step was done. */
	void rememberPrevious(ProfileSkill rating) {
		this.previousLevel = rating.level();
		this.previousYears = rating.years();
	}

	/** The profile's rating of the skill before the step was done, if it had one. */
	Optional<ProfileSkill> previous() {
		return Optional.ofNullable(previousLevel)
				.map(level -> new ProfileSkill(id.skillId(), level, previousYears));
	}

	/** The rating the done step gave the skill: intermediate, keeping the years from before. */
	ProfileSkill learned() {
		return new ProfileSkill(id.skillId(), Gap.KNOWN_FROM, previousYears == null ? 0 : previousYears);
	}

	Completion toCompletion(SkillGraph graph) {
		return new Completion(graph.require(id.skillId()), hours, completedAt);
	}
}
