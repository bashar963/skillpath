package dev.skillpath.path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import dev.skillpath.gap.Gap;
import dev.skillpath.gap.Gap.MissingSkill;
import dev.skillpath.gap.GapKind;
import dev.skillpath.gap.GapReason;
import dev.skillpath.gap.TargetSkills;
import dev.skillpath.gap.TargetSource;
import dev.skillpath.profile.Goal;
import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import dev.skillpath.skillgraph.SkillOrigin;
import java.util.List;
import org.junit.jupiter.api.Test;

class LearningPathTest {

	private static final Skill SQL = skill(92, "SQL");
	private static final Skill POSTGRESQL = skill(14, "PostgreSQL");
	private static final Skill JAVA = skill(56, "Java");
	private static final Skill SPRING_BOOT = skill(80, "Spring Boot");
	private static final Skill DOCKER = skill(13, "Docker");

	private static final SkillGraph GRAPH = SkillGraph.builder()
			.root(SQL).child(POSTGRESQL, SQL.id())
			.root(JAVA).child(SPRING_BOOT, JAVA.id())
			.root(DOCKER)
			.build();

	/** The goal names Spring Boot before PostgreSQL; the gap lists missing skills by depth. */
	private static final Gap GAP = gap(List.of(SPRING_BOOT, POSTGRESQL),
			missing(JAVA, GapKind.PREREQUISITE), missing(SQL, GapKind.PREREQUISITE), missing(DOCKER, GapKind.ADDED),
			missing(POSTGRESQL, GapKind.TARGET), missing(SPRING_BOOT, GapKind.TARGET));

	@Test
	void finishesOneChainBeforeStartingTheNextInTheGoalsOrder() {
		var path = LearningPath.of(GAP, GRAPH, 10);

		assertThat(path.steps()).extracting(Step::skill).containsExactly(JAVA, SPRING_BOOT, SQL, POSTGRESQL, DOCKER);
		assertThat(path.steps()).extracting(Step::number).containsExactly(1, 2, 3, 4, 5);
	}

	@Test
	void eachStepNamesTheEarlierStepsItBuildsOn() {
		var path = LearningPath.of(GAP, GRAPH, 10);

		assertThat(path.steps().get(1).buildsOn()).containsExactly(JAVA);
		assertThat(path.steps().get(0).buildsOn()).isEmpty();
	}

	@Test
	void aPrerequisiteTheUserKnowsIsNotAStepButStillExplainsTheFocus() {
		var gap = gap(List.of(POSTGRESQL), missing(POSTGRESQL, GapKind.TARGET));

		var step = LearningPath.of(gap, GRAPH, 10).steps().getFirst();

		assertThat(step.buildsOn()).isEmpty();
		assertThat(step.focus()).isEqualTo("Learn PostgreSQL, building on SQL. Your goal needs it.");
	}

	@Test
	void estimatesAndSchedulesByWeek() {
		var gap = gap(List.of(SPRING_BOOT),
				missing(JAVA, GapKind.PREREQUISITE),
				new MissingSkill(SPRING_BOOT, GapKind.TARGET, GapReason.BEGINNER_ONLY));

		var path = LearningPath.of(gap, GRAPH, 15);

		assertThat(path.steps()).extracting(Step::hours)
				.containsExactly(LearningPath.NEW_ROOT_HOURS, LearningPath.NEW_CHILD_HOURS / 2);
		assertThat(path.steps().get(0)).extracting(Step::startWeek, Step::endWeek).containsExactly(1, 3);
		assertThat(path.steps().get(1)).extracting(Step::startWeek, Step::endWeek).containsExactly(3, 4);
		assertThat(path.totalHours()).isEqualTo(52);
		assertThat(path.weeks()).isEqualTo(4);
	}

	@Test
	void anEmptyGapIsAnEmptyPath() {
		var path = LearningPath.of(gap(List.of(SQL)), GRAPH, 10);

		assertThat(path.steps()).isEmpty();
		assertThat(path.weeks()).isZero();
	}

	@Test
	void needsAtLeastOneHourAWeek() {
		assertThatIllegalArgumentException().isThrownBy(() -> LearningPath.of(GAP, GRAPH, 0));
	}

	private static Gap gap(List<Skill> targets, MissingSkill... missing) {
		return new Gap(new Goal.Role("Backend developer"), new TargetSkills(targets, TargetSource.ROLE_TEMPLATE, "test"),
				List.of(missing), List.of(), List.of());
	}

	private static MissingSkill missing(Skill skill, GapKind kind) {
		return new MissingSkill(skill, kind, GapReason.NOT_IN_PROFILE);
	}

	private static Skill skill(int id, String name) {
		return new Skill(id, name, SkillOrigin.CATALOG);
	}
}
