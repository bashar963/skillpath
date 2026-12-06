package dev.skillpath.profile;

import dev.skillpath.profile.dto.ProfileRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.verifyNoInteractions;

import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillCatalog;
import dev.skillpath.skillgraph.SkillGraph;
import dev.skillpath.skillgraph.SkillOrigin;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.data.core.TypeInformation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(ProfileController.class)
class ProfileControllerTest {

	private static final Profile SAM = new Profile(1, "Sam", 6, List.of(
			new ProfileSkill(124, Proficiency.EXPERT, 6),
			new ProfileSkill(110, Proficiency.ADVANCED, 5)),
			new Goal.Stack(80));

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private ProfileService profiles;

	@MockitoBean
	private SkillCatalog catalog;

	@BeforeEach
	void graph() {
		given(catalog.graph()).willReturn(SkillGraph.builder()
				.root(new Skill(110, "Android", SkillOrigin.CATALOG))
				.child(new Skill(124, "Kotlin", SkillOrigin.CATALOG), 110)
				.root(new Skill(56, "Java", SkillOrigin.CATALOG))
				.child(new Skill(80, "Spring Boot", SkillOrigin.CATALOG), 56)
				.build());
	}

	@Test
	void createsAProfileWithAStackGoal() {
		given(profiles.create(any())).willReturn(SAM);

		assertThat(mvc.post().uri("/api/v1/profiles").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Sam", "yearsOfExperience": 6,
				 "skills": [{"skillId": 124, "level": "EXPERT", "years": 6},
				            {"skillId": 110, "level": "ADVANCED", "years": 5}],
				 "goal": {"type": "stack", "skillId": 80}}
				"""))
				.hasStatus(HttpStatus.CREATED)
				.hasHeader("Location", "/api/v1/profiles/1")
				.bodyJson().isLenientlyEqualTo("""
						{"id": 1, "name": "Sam",
						 "skills": [{"skillId": 110, "name": "Android"}, {"skillId": 124, "name": "Kotlin"}],
						 "goal": {"type": "stack", "skillId": 80}}
						""");
		then(profiles).should().create(new ProfileRequest("Sam", 6, SAM.skills(), new Goal.Stack(80)));
	}

	@Test
	void listsOnePageOfProfilesSortedByIdByDefault() {
		given(profiles.list(any())).willAnswer(call -> new PageImpl<>(List.of(SAM), call.getArgument(0), 21));

		assertThat(mvc.get().uri("/api/v1/profiles?size=1"))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						{"content": [{"id": 1, "name": "Sam", "skillCount": 2}],
						 "page": {"size": 1, "number": 0, "totalElements": 21, "totalPages": 21}}
						""");
		then(profiles).should().list(PageRequest.of(0, 1, Sort.by("id")));
	}

	@Test
	void pageSizeIsCapped() {
		given(profiles.list(any())).willAnswer(call -> Page.empty(call.getArgument(0)));

		assertThat(mvc.get().uri("/api/v1/profiles?size=5000")).hasStatusOk();
		then(profiles).should().list(PageRequest.of(0, 100, Sort.by("id")));
	}

	@Test
	void unknownSortPropertyIsABadRequest() {
		given(profiles.list(any())).willThrow(
				new PropertyReferenceException("vibes", TypeInformation.of(Profile.class), List.of()));

		assertThat(mvc.get().uri("/api/v1/profiles?sort=vibes"))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().isLenientlyEqualTo("""
						{"detail": "Cannot sort by 'vibes'"}
						""");
	}

	@Test
	void changesTheGoalToARole() {
		var role = new Goal.Role("Backend developer");
		given(profiles.changeGoal(eq(1L), any())).willReturn(
				new Profile(SAM.id(), SAM.name(), SAM.yearsOfExperience(), SAM.skills(), role));

		assertThat(mvc.put().uri("/api/v1/profiles/1/goal").contentType(MediaType.APPLICATION_JSON).content("""
				{"type": "role", "title": "Backend developer"}
				"""))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						{"goal": {"type": "role", "title": "Backend developer"}}
						""");
		then(profiles).should().changeGoal(1L, role);
	}

	@Test
	void blankGoalVariantFieldsAreRejected() {
		assertThat(mvc.put().uri("/api/v1/profiles/1/goal").contentType(MediaType.APPLICATION_JSON).content("""
				{"type": "project", "description": " "}
				"""))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().isLenientlyEqualTo("""
						{"errors": [{"field": "description", "message": "must not be blank"}]}
						""");
		verifyNoInteractions(profiles);
	}

	@Test
	void unknownGoalTypeIsRejected() {
		assertThat(mvc.put().uri("/api/v1/profiles/1/goal").contentType(MediaType.APPLICATION_JSON).content("""
				{"type": "vibes"}
				"""))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().isLenientlyEqualTo("""
						{"detail": "Request body is not valid JSON"}
						""");
		verifyNoInteractions(profiles);
	}

	@Test
	void missingNumberNamesTheFieldPath() {
		assertThat(mvc.post().uri("/api/v1/profiles").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Sam", "skills": [{"skillId": 124, "level": "EXPERT"}], "goal": {"type": "stack", "skillId": 80}}
				"""))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().isLenientlyEqualTo("""
						{"detail": "Missing or invalid value for 'skills[0].years'"}
						""");
	}

	@Test
	void unknownProfileIsAProblemDetail() {
		given(profiles.get(42)).willThrow(new UnknownProfileException(42));

		assertThat(mvc.get().uri("/api/v1/profiles/42"))
				.hasStatus(HttpStatus.NOT_FOUND)
				.bodyJson().isLenientlyEqualTo("""
						{"title": "Unknown profile", "profileId": 42}
						""");
	}
}
