package dev.skillpath.gap;

import static dev.skillpath.gap.TestGraph.DOCKER;
import static dev.skillpath.gap.TestGraph.JAVA;
import static dev.skillpath.gap.TestGraph.SPRING_BOOT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import dev.skillpath.gap.Gap.MissingSkill;
import dev.skillpath.profile.Goal;
import dev.skillpath.profile.UnknownProfileException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(GapController.class)
class GapControllerTest {

	private static final Gap GAP = new Gap(new Goal.Stack(SPRING_BOOT.id()),
			new TargetSkills(List.of(SPRING_BOOT), TargetSource.STACK, "The goal is the Spring Boot stack."),
			List.of(new MissingSkill(JAVA, GapKind.PREREQUISITE, GapReason.NOT_IN_PROFILE),
					new MissingSkill(SPRING_BOOT, GapKind.TARGET, GapReason.NOT_IN_PROFILE)),
			List.of(), List.of());

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private GapService gaps;

	@Test
	void showsTheGapWithItsSource() {
		given(gaps.analyse(1)).willReturn(GAP);

		assertThat(mvc.get().uri("/api/v1/profiles/1/gap"))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						{"profileId": 1,
						 "goal": {"type": "stack", "skillId": 80},
						 "targets": {"source": "STACK", "skills": [{"id": 80, "name": "Spring Boot"}]},
						 "missing": [{"id": 56, "name": "Java", "kind": "PREREQUISITE", "reason": "NOT_IN_PROFILE"},
						             {"id": 80, "name": "Spring Boot", "kind": "TARGET"}],
						 "covered": [], "removed": []}
						""");
	}

	@Test
	void addsAndRemovesSkills() {
		given(gaps.addSkill(1, DOCKER.id())).willReturn(GAP);
		given(gaps.removeSkill(1, JAVA.id())).willReturn(GAP);

		assertThat(mvc.put().uri("/api/v1/profiles/1/gap/skills/13")).hasStatusOk();
		assertThat(mvc.delete().uri("/api/v1/profiles/1/gap/skills/56")).hasStatusOk();

		then(gaps).should().addSkill(1, DOCKER.id());
		then(gaps).should().removeSkill(1, JAVA.id());
	}

	@Test
	void unknownProfileIsAProblemDetail() {
		given(gaps.analyse(42)).willThrow(new UnknownProfileException(42));

		assertThat(mvc.get().uri("/api/v1/profiles/42/gap")).hasStatus(HttpStatus.NOT_FOUND);
	}
}
