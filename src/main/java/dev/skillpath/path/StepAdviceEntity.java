package dev.skillpath.path;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

/** Claude's advice for one step of one profile's path. */
@Entity
@Table(name = "step_advice")
class StepAdviceEntity {

	@Embeddable
	record Key(@Column(name = "profile_id") long profileId, @Column(name = "skill_id") int skillId) {
	}

	@EmbeddedId
	private Key id;

	@Column(nullable = false, length = 500)
	private String focus;

	@Column(nullable = false)
	private int hours;

	@Column(nullable = false, length = 100)
	private String model;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected StepAdviceEntity() {
		// for JPA
	}

	StepAdviceEntity(long profileId, int skillId, Advice advice, String model, Instant createdAt) {
		this.id = new Key(profileId, skillId);
		this.focus = advice.focus();
		this.hours = advice.hours();
		this.model = model;
		this.createdAt = createdAt;
	}

	int skillId() {
		return id.skillId();
	}

	Advice advice() {
		return new Advice(focus, hours);
	}
}
