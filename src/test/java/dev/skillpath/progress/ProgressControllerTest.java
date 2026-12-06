package dev.skillpath.progress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import dev.skillpath.gap.Gap;
import dev.skillpath.gap.Gap.MissingSkill;
import dev.skillpath.gap.GapKind;
import dev.skillpath.gap.GapReason;
import dev.skillpath.gap.TargetSkills;
import dev.skillpath.gap.TargetSource;
import dev.skillpath.path.LearningPath;
import dev.skillpath.profile.Goal;
import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import dev.skillpath.skillgraph.SkillOrigin;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(ProgressController.class)
class ProgressControllerTest {

	private static final Skill JAVA = new Skill(56, "Java", SkillOrigin.CATALOG);
	private static final Skill DOCKER = new Skill(13, "Docker", SkillOrigin.CATALOG);
	private static final SkillGraph GRAPH = SkillGraph.builder().root(JAVA).root(DOCKER).build();
	private static final Instant ACCEPTED = Instant.parse("2026-12-01T09:00:00Z");

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private ProgressService progress;

	@Test
	void showsDoneNextAndChangesTaggedByType() {
		var plan = new Plan(10, List.of(new PlannedStep(JAVA, 40)), ACCEPTED);
		var path = LearningPath.of(gap(DOCKER), GRAPH, 10);
		given(progress.progress(1)).willReturn(Progress.of(plan, path, List.of()));

		assertThat(mvc.get().uri("/api/v1/profiles/1/progress"))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						{"profileId": 1, "hoursPerWeek": 10, "planAcceptedAt": "2026-12-01T09:00:00Z",
						 "stepsDone": 0, "stepsLeft": 1, "percentDone": 0,
						 "summary": "0 of 1 steps done (0% of the hours). Next: Docker, weeks 1 to 4. The path changed since you accepted it (2 changes).",
						 "remaining": [{"number": 1, "skill": {"id": 13, "name": "Docker"}, "hours": 40}],
						 "changes": [
						   {"type": "dropped", "skill": {"id": 56, "name": "Java"}, "reason": "NOT_NEEDED",
						    "message": "Java was dropped: your goal no longer needs it."},
						   {"type": "added", "skill": {"id": 13, "name": "Docker"}, "step": 1,
						    "message": "Docker was added as step 1 (weeks 1 to 4): your goal now needs it."}]}
						""");
	}

	@Test
	void progressBeforeAnyPlanIsAProblemThatSaysHowToStart() {
		given(progress.progress(1)).willThrow(new NoPlanException(1));

		assertThat(mvc.get().uri("/api/v1/profiles/1/progress"))
				.hasStatus(HttpStatus.NOT_FOUND)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().isLenientlyEqualTo("""
						{"title": "No plan", "profileId": 1}
						""");
	}

	@Test
	void markingASkillThatIsNotAStepIsAConflict() {
		given(progress.complete(1, 56)).willThrow(new StepNotOnPathException(1, 56, "Java"));

		assertThat(mvc.put().uri("/api/v1/profiles/1/progress/steps/56"))
				.hasStatus(HttpStatus.CONFLICT)
				.bodyJson().isLenientlyEqualTo("""
						{"detail": "Java is not a step of profile 1's path", "skillId": 56}
						""");
	}

	@Test
	void hoursPerWeekMustBeSensible() {
		assertThat(mvc.put().uri("/api/v1/profiles/1/progress/plan?hoursPerWeek=61"))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().isLenientlyEqualTo("""
						{"errors": [{"field": "hoursPerWeek"}]}
						""");
	}

	private static Gap gap(Skill target) {
		return new Gap(new Goal.Stack(target.id()), new TargetSkills(List.of(target), TargetSource.STACK, "test"),
				List.of(new MissingSkill(target, GapKind.TARGET, GapReason.NOT_IN_PROFILE)), List.of(), List.of());
	}
}
