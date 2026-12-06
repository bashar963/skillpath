package dev.skillpath.skillgraph;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

/** A user-added skill. Ids start at 100000 so they never collide with catalog ids. */
@Entity
@Table(name = "custom_skill")
class CustomSkillEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "custom_skill_seq")
	@SequenceGenerator(name = "custom_skill_seq", sequenceName = "custom_skill_seq", allocationSize = 1)
	private Integer id;

	@Column(nullable = false, unique = true, length = 100)
	private String name;

	@Column(name = "parent_id")
	private Integer parentId;

	protected CustomSkillEntity() {
		// for JPA
	}

	CustomSkillEntity(String name, Integer parentId) {
		this.name = name;
		this.parentId = parentId;
	}

	SkillDefinition toDefinition() {
		return new SkillDefinition(new Skill(id, name, SkillOrigin.CUSTOM), parentId);
	}
}
