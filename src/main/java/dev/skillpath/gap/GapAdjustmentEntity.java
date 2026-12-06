package dev.skillpath.gap;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/** One user change to a profile's gap: a skill added to it or removed from it. */
@Entity
@Table(name = "gap_adjustment")
class GapAdjustmentEntity {

	enum Action { ADD, REMOVE }

	@Embeddable
	record Key(@Column(name = "profile_id") long profileId, @Column(name = "skill_id") int skillId) {
	}

	@EmbeddedId
	private Key id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Action action;

	protected GapAdjustmentEntity() {
		// for JPA
	}

	GapAdjustmentEntity(long profileId, int skillId, Action action) {
		this.id = new Key(profileId, skillId);
		this.action = action;
	}

	int skillId() {
		return id.skillId();
	}

	Action action() {
		return action;
	}
}
