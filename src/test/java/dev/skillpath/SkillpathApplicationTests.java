package dev.skillpath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.skillpath.gap.GapService;
import dev.skillpath.gap.TargetSource;
import dev.skillpath.path.PathService;
import dev.skillpath.profile.Goal;
import dev.skillpath.profile.Proficiency;
import dev.skillpath.profile.Profile;
import dev.skillpath.profile.ProfileService;
import dev.skillpath.profile.ProfileSkill;
import dev.skillpath.profile.dto.ProfileRequest;
import dev.skillpath.profile.dto.SkillRating;
import dev.skillpath.progress.PathChange;
import dev.skillpath.progress.ProgressService;
import dev.skillpath.skillgraph.SkillCatalog;
import dev.skillpath.skillgraph.SkillOrigin;
import dev.skillpath.skillgraph.dto.NewCustomSkill;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:skillpath-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SkillpathApplicationTests {

	@Autowired
	private SkillCatalog catalog;

	@Autowired
	private ProfileService profiles;

	@Autowired
	private GapService gaps;

	@Autowired
	private PathService paths;

	@Autowired
	private ProgressService progress;

	@Autowired
	private MockMvcTester mvc;

	@Test
	void openApiDocumentListsTheVersionedEndpoints() {
		assertThat(mvc.get().uri("/v3/api-docs"))
				.hasStatusOk()
				.bodyJson()
				.hasPathSatisfying("$.paths", paths -> assertThat(paths).asMap()
						.containsKeys("/api/v1/skills", "/api/v1/profiles", "/api/v1/profiles/{id}/goal"));
		assertThat(mvc.get().uri("/swagger-ui.html")).hasStatus3xxRedirection();
	}

	@Test
	void customSkillIsStoredAndJoinsTheCatalogGraph() {
		var sql = catalog.graph().findByName("SQL").orElseThrow();

		var custom = catalog.addCustomSkill(new NewCustomSkill("Query tuning", sql.id()));

		assertThat(custom.id()).isGreaterThanOrEqualTo(100_000);
		assertThat(custom.origin()).isEqualTo(SkillOrigin.CUSTOM);
		assertThat(catalog.graph().size()).isEqualTo(101);
		assertThat(catalog.graph().prerequisitesOf(custom.id())).containsExactly(sql);
	}

	@Test
	void gapFollowsTheGoalAndTheUsersAdjustments() {
		var sam = profiles.create(new ProfileRequest("Sam", 6,
				List.of(new ProfileSkill(124, Proficiency.EXPERT, 6)), new Goal.Role("Backend developer")));

		var gap = gaps.analyse(sam.id());
		assertThat(gap.targets().source()).isEqualTo(TargetSource.ROLE_TEMPLATE);
		assertThat(gap.missing()).extracting(m -> m.skill().name()).contains("SQL", "PostgreSQL", "Docker");

		var docker = catalog.graph().findByName("Docker").orElseThrow();
		var adjusted = gaps.removeSkill(sam.id(), docker.id());
		assertThat(adjusted.missing()).extracting(m -> m.skill().name()).doesNotContain("Docker");
		assertThat(adjusted.removed()).containsExactly(docker);

		assertThat(gaps.resetAdjustments(sam.id()).removed()).isEmpty();
	}

	@Test
	void pathFollowsTheGap() {
		var sam = profiles.create(new ProfileRequest("Sam", 6,
				List.of(new ProfileSkill(124, Proficiency.EXPERT, 6)), new Goal.Stack(80)));

		var path = paths.pathFor(sam.id(), 10);

		assertThat(path.steps()).extracting(step -> step.skill().name()).containsExactly("Java", "Spring Boot");
		assertThat(path.weeks()).isEqualTo(7);
	}

	@Test
	void progressMarksStepsDoneAndExplainsHowThePathChanged() {
		var sam = profiles.create(new ProfileRequest("Sam", 6,
				List.of(new ProfileSkill(124, Proficiency.EXPERT, 6)), new Goal.Stack(80)));
		var java = catalog.graph().findByName("Java").orElseThrow();
		var docker = catalog.graph().findByName("Docker").orElseThrow();

		progress.acceptPath(sam.id(), 10);
		var afterJava = progress.complete(sam.id(), java.id());
		assertThat(afterJava.next()).get().extracting(step -> step.skill().name()).isEqualTo("Spring Boot");
		assertThat(profiles.get(sam.id()).skill(java.id())).contains(new ProfileSkill(java.id(), Proficiency.INTERMEDIATE, 0));

		profiles.changeGoal(sam.id(), new Goal.Stack(docker.id()));
		assertThat(progress.progress(sam.id()).changes()).extracting(PathChange::message).startsWith(
				"Spring Boot was dropped: your goal no longer needs it.",
				"Docker was added as step 1 (weeks 1 to 4): your goal now needs it.");

		progress.undo(sam.id(), java.id());
		assertThat(profiles.get(sam.id()).skill(java.id())).isEmpty();
	}

	@Test
	void profileIsStoredAndUpdated() {
		var created = profiles.create(new ProfileRequest("Sam", 6,
				List.of(new ProfileSkill(124, Proficiency.EXPERT, 6)), new Goal.Stack(80)));

		profiles.rateSkill(created.id(), 92, new SkillRating(Proficiency.BEGINNER, 1));
		profiles.changeGoal(created.id(), new Goal.Role("Backend developer"));

		var stored = profiles.get(created.id());
		assertThat(stored.skills()).containsExactlyInAnyOrder(
				new ProfileSkill(124, Proficiency.EXPERT, 6), new ProfileSkill(92, Proficiency.BEGINNER, 1));
		assertThat(stored.goal()).isEqualTo(new Goal.Role("Backend developer"));
		assertThat(profiles.list(PageRequest.of(0, 10, Sort.by("name"))).getContent())
				.extracting(Profile::id).contains(stored.id());
	}

	/** The web layer turns this exception into a 400, so the repository must not wrap it. */
	@Test
	void sortingByAnUnknownPropertyFailsWithAPropertyReference() {
		assertThatThrownBy(() -> profiles.list(PageRequest.of(0, 10, Sort.by("vibes"))))
				.isInstanceOf(PropertyReferenceException.class);
	}
}
