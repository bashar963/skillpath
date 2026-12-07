package dev.skillpath.gap;

import static dev.skillpath.gap.TestGraph.DOCKER;
import static dev.skillpath.gap.TestGraph.GIT;
import static dev.skillpath.gap.TestGraph.GRAPH;
import static dev.skillpath.gap.TestGraph.JAVA;
import static dev.skillpath.gap.TestGraph.POSTGRESQL;
import static dev.skillpath.gap.TestGraph.REACT;
import static dev.skillpath.gap.TestGraph.REST_API;
import static dev.skillpath.gap.TestGraph.SPRING_BOOT;
import static dev.skillpath.gap.TestGraph.SQL;
import static org.assertj.core.api.Assertions.assertThat;

import dev.skillpath.gap.GoalTemplates.RoleTemplate;
import dev.skillpath.profile.Goal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GoalResolverTest {

	private final GoalResolver resolver = new GoalResolver(new GoalTemplates(
			List.of(new RoleTemplate("Backend developer", List.of("backend", "back end"),
							List.of("SQL", "REST API", "Docker")),
					new RoleTemplate("Data engineer", List.of("data engineer"), List.of("SQL")),
					new RoleTemplate("Frontend developer", List.of("front end", "web developer"), List.of("React.js")),
					new RoleTemplate("Full-stack developer", List.of("full stack", "fullstack"), List.of("React.js", "REST API"))),
			Map.of("React.js", List.of("React"))));

	@Test
	void aStackGoalTargetsItsSkill() {
		var targets = resolver.resolve(new Goal.Stack(SPRING_BOOT.id()), GRAPH);

		assertThat(targets.source()).isEqualTo(TargetSource.STACK);
		assertThat(targets.skills()).containsExactly(SPRING_BOOT);
	}

	@Test
	void aRoleMatchesATemplateByAliasAndKeepsTheSkillsItsTitleNames() {
		var targets = resolver.resolve(new Goal.Role("Senior Back-End engineer (Java)"), GRAPH);

		assertThat(targets.source()).isEqualTo(TargetSource.ROLE_TEMPLATE);
		assertThat(targets.skills()).containsExactly(JAVA, SQL, REST_API, DOCKER);
		assertThat(targets.explanation()).contains("Backend developer");
	}

	@Test
	void theAliasThatSaysMostAboutTheRoleWinsNotTheLongest() {
		var fullStack = resolver.resolve(new Goal.Role("Full stack web developer"), GRAPH);
		assertThat(fullStack.explanation()).contains("Full-stack developer");
		assertThat(fullStack.skills()).containsExactly(REACT, REST_API);

		assertThat(resolver.resolve(new Goal.Role("Web developer"), GRAPH).explanation())
				.contains("Frontend developer");
	}

	@Test
	void equalEvidenceGoesToTheRoleNamedFirst() {
		assertThat(resolver.resolve(new Goal.Role("Fullstack or front end, not sure"), GRAPH).explanation())
				.contains("Full-stack developer");
		assertThat(resolver.resolve(new Goal.Role("Front end or fullstack, not sure"), GRAPH).explanation())
				.contains("Frontend developer");
	}

	@Test
	void anUnknownRoleFallsBackToTheSkillsItNames() {
		var targets = resolver.resolve(new Goal.Role("Git wrangler"), GRAPH);

		assertThat(targets.source()).isEqualTo(TargetSource.KEYWORDS);
		assertThat(targets.skills()).containsExactly(GIT);
	}

	@Test
	void aProjectTargetsTheSkillsItsDescriptionNames() {
		var targets = resolver.resolve(new Goal.Project("A React app over a Spring Boot API on PostgreSQL"), GRAPH);

		assertThat(targets.source()).isEqualTo(TargetSource.KEYWORDS);
		assertThat(targets.skills()).containsExactly(REACT, SPRING_BOOT, TestGraph.API, POSTGRESQL);
	}

	@Test
	void nothingRecognisedMeansNoTargetsAndSaysSo() {
		var targets = resolver.resolve(new Goal.Project("Something to help my grandmother bake"), GRAPH);

		assertThat(targets.source()).isEqualTo(TargetSource.NONE);
		assertThat(targets.skills()).isEmpty();
		assertThat(targets.explanation()).contains("by hand");
	}
}
