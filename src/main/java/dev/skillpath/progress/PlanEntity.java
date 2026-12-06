package dev.skillpath.progress;

import dev.skillpath.skillgraph.SkillGraph;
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

/** Storage shape of a {@link Plan}: one row per profile, its steps in path order. */
@Entity
@Table(name = "progress_plan")
class PlanEntity {

	@Embeddable
	record StepRow(@Column(name = "skill_id") int skillId, @Column(name = "hours") int hours) {
	}

	@Id
	@Column(name = "profile_id")
	private Long profileId;

	@Column(name = "hours_per_week", nullable = false)
	private int hoursPerWeek;

	@Column(name = "accepted_at", nullable = false)
	private Instant acceptedAt;

	@ElementCollection
	@CollectionTable(name = "progress_plan_step", joinColumns = @JoinColumn(name = "profile_id"))
	@OrderColumn(name = "step_index")
	private List<StepRow> steps = new ArrayList<>();

	protected PlanEntity() {
		// for JPA
	}

	PlanEntity(long profileId, Plan plan) {
		this.profileId = profileId;
		replace(plan);
	}

	void replace(Plan plan) {
		this.hoursPerWeek = plan.hoursPerWeek();
		this.acceptedAt = plan.acceptedAt();
		this.steps.clear();
		plan.steps().forEach(step -> steps.add(new StepRow(step.skill().id(), step.hours())));
	}

	Plan toPlan(SkillGraph graph) {
		var planned = steps.stream().map(row -> new PlannedStep(graph.require(row.skillId()), row.hours())).toList();
		return new Plan(hoursPerWeek, planned, acceptedAt);
	}
}
