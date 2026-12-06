package dev.skillpath.gap;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** A goal as Claude read it: the skills it picked, in its order, each with a reason. */
@Entity
@Table(name = "goal_interpretation")
class GoalInterpretationEntity {

	@Embeddable
	record Pick(@Column(name = "skill_id") int skillId, @Column(name = "reason") String reason) {
	}

	@Id
	@Column(name = "goal_key")
	private String goalKey;

	@Column(name = "goal_text", nullable = false, length = 2000)
	private String goalText;

	@Column(nullable = false, length = 1000)
	private String summary;

	@Column(nullable = false, length = 100)
	private String model;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@ElementCollection
	@CollectionTable(name = "goal_interpretation_skill", joinColumns = @JoinColumn(name = "goal_key"))
	@OrderColumn(name = "skill_index")
	private List<Pick> picks = new ArrayList<>();

	protected GoalInterpretationEntity() {
		// for JPA
	}

	GoalInterpretationEntity(String goalKey, String goalText, String summary, String model, Instant createdAt,
			List<Pick> picks) {
		this.goalKey = goalKey;
		this.goalText = goalText;
		this.summary = summary;
		this.model = model;
		this.createdAt = createdAt;
		this.picks.addAll(picks);
	}

	String summary() {
		return summary;
	}

	String model() {
		return model;
	}

	List<Pick> picks() {
		return List.copyOf(picks);
	}
}
