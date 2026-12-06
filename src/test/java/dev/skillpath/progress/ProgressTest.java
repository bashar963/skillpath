package dev.skillpath.progress;

import static org.assertj.core.api.Assertions.assertThat;

import dev.skillpath.gap.Gap;
import dev.skillpath.gap.Gap.CoveredSkill;
import dev.skillpath.gap.Gap.MissingSkill;
import dev.skillpath.gap.GapKind;
import dev.skillpath.gap.GapReason;
import dev.skillpath.gap.TargetSkills;
import dev.skillpath.gap.TargetSource;
import dev.skillpath.path.LearningPath;
import dev.skillpath.path.Step;
import dev.skillpath.profile.Goal;
import dev.skillpath.profile.Proficiency;
import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import dev.skillpath.skillgraph.SkillOrigin;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProgressTest {

	private static final Skill JAVA = skill(56, "Java");
	private static final Skill SPRING_BOOT = skill(80, "Spring Boot");
	private static final Skill DOCKER = skill(13, "Docker");

	private static final SkillGraph GRAPH = SkillGraph.builder()
			.root(JAVA).child(SPRING_BOOT, JAVA.id())
			.root(DOCKER)
			.build();

	private static final Instant ACCEPTED = Instant.parse("2026-12-01T09:00:00Z");

	/** Java (40 h) then Spring Boot (24 h), at 8 hours a week. */
	private static final LearningPath JAVA_THEN_BOOT = path(gap(List.of(SPRING_BOOT), List.of(),
			missing(JAVA, GapKind.PREREQUISITE), missing(SPRING_BOOT, GapKind.TARGET)));

	private static final Plan PLAN = Plan.of(JAVA_THEN_BOOT, ACCEPTED);

	@Test
	void anUnchangedPathHasNoChangesAndTheFirstStepIsNext() {
		var progress = Progress.of(PLAN, JAVA_THEN_BOOT, List.of());

		assertThat(progress.changes()).isEmpty();
		assertThat(progress.next()).get().extracting(Step::skill).isEqualTo(JAVA);
		assertThat(progress.percentDone()).isZero();
	}

	@Test
	void aDoneStepLeavesThePathWithoutCountingAsAChange() {
		var learnedJava = path(gap(List.of(SPRING_BOOT), List.of(new CoveredSkill(JAVA, Proficiency.INTERMEDIATE)),
				missing(SPRING_BOOT, GapKind.TARGET)));

		var progress = Progress.of(PLAN, learnedJava, List.of(done(JAVA, 40)));

		assertThat(progress.changes()).isEmpty();
		assertThat(progress.done()).extracting(Completion::skill).containsExactly(JAVA);
		assertThat(progress.next()).get().extracting(Step::skill).isEqualTo(SPRING_BOOT);
		assertThat(progress.percentDone()).isEqualTo(62);
	}

	@Test
	void aNewGoalDropsAndAddsStepsAndSaysWhy() {
		var docker = path(gap(List.of(DOCKER), List.of(), missing(DOCKER, GapKind.TARGET)));

		var progress = Progress.of(PLAN, docker, List.of());

		assertThat(progress.changes()).containsExactly(
				new PathChange.Dropped(JAVA, DropReason.NOT_NEEDED),
				new PathChange.Dropped(SPRING_BOOT, DropReason.NOT_NEEDED),
				new PathChange.Added(docker.steps().getFirst()),
				new PathChange.Resized(64, 40, 8, 5));
		assertThat(progress.changes()).extracting(PathChange::message).containsExactly(
				"Java was dropped: your goal no longer needs it.",
				"Spring Boot was dropped: your goal no longer needs it.",
				"Docker was added as step 1 (weeks 1 to 5): your goal now needs it.",
				"The path is now about 40 hours (5 weeks) instead of 64 hours (8 weeks).");
	}

	@Test
	void aSkillRatedInTheProfileIsDroppedAsCovered() {
		var rated = path(gap(List.of(SPRING_BOOT), List.of(new CoveredSkill(JAVA, Proficiency.ADVANCED)),
				missing(SPRING_BOOT, GapKind.TARGET)));

		var progress = Progress.of(PLAN, rated, List.of());

		assertThat(progress.changes()).first().isEqualTo(new PathChange.Dropped(JAVA, DropReason.COVERED));
	}

	@Test
	void aDoneSkillBackOnThePathIsNoLongerDone() {
		var progress = Progress.of(PLAN, JAVA_THEN_BOOT, List.of(done(JAVA, 40)));

		assertThat(progress.done()).isEmpty();
		assertThat(progress.changes()).isEmpty();
	}

	@Test
	void everythingDoneIsAHundredPercent() {
		var empty = path(gap(List.of(SPRING_BOOT), List.of()));

		var progress = Progress.of(PLAN, empty, List.of(done(JAVA, 40), done(SPRING_BOOT, 24)));

		assertThat(progress.next()).isEmpty();
		assertThat(progress.percentDone()).isEqualTo(100);
		assertThat(progress.changes()).isEmpty();
	}

	private static LearningPath path(Gap gap) {
		return LearningPath.of(gap, GRAPH, 8);
	}

	private static Gap gap(List<Skill> targets, List<CoveredSkill> covered, MissingSkill... missing) {
		return new Gap(new Goal.Stack(targets.getFirst().id()),
				new TargetSkills(targets, TargetSource.STACK, "test"), List.of(missing), covered, List.of());
	}

	private static MissingSkill missing(Skill skill, GapKind kind) {
		return new MissingSkill(skill, kind, GapReason.NOT_IN_PROFILE);
	}

	private static Completion done(Skill skill, int hours) {
		return new Completion(skill, hours, ACCEPTED.plusSeconds(3600));
	}

	private static Skill skill(int id, String name) {
		return new Skill(id, name, SkillOrigin.CATALOG);
	}
}
