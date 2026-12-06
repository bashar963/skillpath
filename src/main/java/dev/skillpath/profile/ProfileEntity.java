package dev.skillpath.profile;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/**
 * Storage shape of a {@link Profile}. The sealed {@link Goal} is flattened into a type column
 * plus the one column each variant needs, and rebuilt with an exhaustive {@code switch}.
 */
@Entity
@Table(name = "profile")
class ProfileEntity {

	enum GoalType { ROLE, PROJECT, STACK }

	@Embeddable
	record SkillRow(
			@Column(name = "skill_id") int skillId,
			@Enumerated(EnumType.STRING) @Column(name = "proficiency") Proficiency proficiency,
			@Column(name = "years") int years) {
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(name = "years_of_experience", nullable = false)
	private int yearsOfExperience;

	@Enumerated(EnumType.STRING)
	@Column(name = "goal_type", nullable = false, length = 20)
	private GoalType goalType;

	@Column(name = "goal_text", length = 2000)
	private String goalText;

	@Column(name = "goal_skill_id")
	private Integer goalSkillId;

	@ElementCollection
	@CollectionTable(name = "profile_skill", joinColumns = @JoinColumn(name = "profile_id"))
	private List<SkillRow> skills = new ArrayList<>();

	protected ProfileEntity() {
		// for JPA
	}

	ProfileEntity(String name, int yearsOfExperience, List<ProfileSkill> skills, Goal goal) {
		update(name, yearsOfExperience, skills, goal);
	}

	void update(String name, int yearsOfExperience, List<ProfileSkill> skills, Goal goal) {
		this.name = name.strip();
		this.yearsOfExperience = yearsOfExperience;
		replaceSkills(skills);
		changeGoal(goal);
	}

	void replaceSkills(List<ProfileSkill> skills) {
		this.skills.clear();
		skills.forEach(this::putSkill);
	}

	void putSkill(ProfileSkill skill) {
		removeSkill(skill.skillId());
		skills.add(new SkillRow(skill.skillId(), skill.level(), skill.years()));
	}

	void removeSkill(int skillId) {
		skills.removeIf(row -> row.skillId() == skillId);
	}

	void changeGoal(Goal goal) {
		switch (goal) {
			case Goal.Role(var title) -> setGoal(GoalType.ROLE, title.strip(), null);
			case Goal.Project(var description) -> setGoal(GoalType.PROJECT, description.strip(), null);
			case Goal.Stack(var skillId) -> setGoal(GoalType.STACK, null, skillId);
		}
	}

	/** Only for a saved entity: a profile always has an id. */
	Profile toProfile() {
		if (id == null) {
			throw new IllegalStateException("Profile '" + name + "' has not been saved yet");
		}
		return new Profile(id, name, yearsOfExperience, skills(), goal());
	}

	List<ProfileSkill> skills() {
		return skills.stream()
				.map(row -> new ProfileSkill(row.skillId(), row.proficiency(), row.years()))
				.toList();
	}

	Goal goal() {
		return switch (goalType) {
			case ROLE -> new Goal.Role(goalText);
			case PROJECT -> new Goal.Project(goalText);
			case STACK -> new Goal.Stack(goalSkillId);
		};
	}

	private void setGoal(GoalType type, String text, Integer skillId) {
		this.goalType = type;
		this.goalText = text;
		this.goalSkillId = skillId;
	}
}
