package dev.skillpath.path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(PathController.class)
class PathControllerTest {

	private static final Skill JAVA = new Skill(56, "Java", SkillOrigin.CATALOG);
	private static final Skill SPRING_BOOT = new Skill(80, "Spring Boot", SkillOrigin.CATALOG);

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private PathService paths;

	@Test
	void showsTheStepsWithASummary() {
		var graph = SkillGraph.builder().root(JAVA).child(SPRING_BOOT, JAVA.id()).build();
		var gap = new Gap(new Goal.Stack(SPRING_BOOT.id()),
				new TargetSkills(List.of(SPRING_BOOT), TargetSource.STACK, "The goal is the Spring Boot stack."),
				List.of(new MissingSkill(JAVA, GapKind.PREREQUISITE, GapReason.NOT_IN_PROFILE),
						new MissingSkill(SPRING_BOOT, GapKind.TARGET, GapReason.NOT_IN_PROFILE)),
				List.of(), List.of());
		given(paths.pathFor(1, 8)).willReturn(LearningPath.of(gap, graph, 8));

		assertThat(mvc.get().uri("/api/v1/profiles/1/path?hoursPerWeek=8"))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						{"profileId": 1, "source": "STACK", "hoursPerWeek": 8, "totalHours": 64, "weeks": 8,
						 "summary": "2 steps, about 64 hours: 8 weeks at 8 hours a week.",
						 "steps": [
						   {"number": 1, "skill": {"id": 56, "name": "Java"}, "kind": "PREREQUISITE",
						    "buildsOn": [], "hours": 40, "startWeek": 1, "endWeek": 5},
						   {"number": 2, "skill": {"id": 80, "name": "Spring Boot"}, "kind": "TARGET",
						    "buildsOn": [{"id": 56, "name": "Java"}], "hours": 24, "startWeek": 6, "endWeek": 8,
						    "focus": "Learn Spring Boot, building on Java. Your goal needs it."}]}
						""");
	}

	@Test
	void hoursPerWeekMustBeSensible() {
		assertThat(mvc.get().uri("/api/v1/profiles/1/path?hoursPerWeek=0"))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().isLenientlyEqualTo("""
						{"detail": "hoursPerWeek must be greater than or equal to 1",
						 "errors": [{"field": "hoursPerWeek"}]}
						""");
		verifyNoInteractions(paths);
	}
}
