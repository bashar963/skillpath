package dev.skillpath.skillgraph;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(SkillController.class)
class SkillControllerTest {

	private static final Skill SQL = new Skill(92, "SQL", SkillOrigin.CATALOG);
	private static final Skill POSTGRES = new Skill(14, "PostgreSQL", SkillOrigin.CATALOG);

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private SkillCatalog catalog;

	@BeforeEach
	void graph() {
		given(catalog.graph()).willReturn(SkillGraph.of(List.of(
				SkillDefinition.root(SQL), SkillDefinition.child(POSTGRES, SQL.id()))));
	}

	@Test
	void listsSkillsFilteredByName() {
		assertThat(mvc.get().uri("/api/v1/skills?q=postgres"))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						[{"id": 14, "name": "PostgreSQL", "origin": "CATALOG"}]
						""");
	}

	@Test
	void showsPrerequisitesAndChildren() {
		assertThat(mvc.get().uri("/api/v1/skills/14"))
				.hasStatusOk()
				.bodyJson().isLenientlyEqualTo("""
						{"id": 14, "name": "PostgreSQL", "prerequisites": [{"id": 92, "name": "SQL"}], "children": []}
						""");
	}

	@Test
	void unknownSkillIsAProblemDetail() {
		assertThat(mvc.get().uri("/api/v1/skills/404"))
				.hasStatus(HttpStatus.NOT_FOUND)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().isLenientlyEqualTo("""
						{"title": "Unknown skill", "status": 404, "skillId": 404}
						""");
	}

	@Test
	void addsACustomSkill() {
		var custom = new Skill(100_000, "PL/pgSQL", SkillOrigin.CUSTOM);
		given(catalog.addCustomSkill(any())).willReturn(custom);
		given(catalog.graph()).willReturn(SkillGraph.of(List.of(SkillDefinition.root(SQL),
				SkillDefinition.child(POSTGRES, SQL.id()), SkillDefinition.child(custom, POSTGRES.id()))));

		assertThat(mvc.post().uri("/api/v1/skills").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "PL/pgSQL", "parentId": 14}
						"""))
				.hasStatus(HttpStatus.CREATED)
				.hasHeader("Location", "/api/v1/skills/100000")
				.bodyJson().isLenientlyEqualTo("""
						{"id": 100000, "origin": "CUSTOM", "prerequisites": [{"name": "SQL"}, {"name": "PostgreSQL"}]}
						""");
	}

	@Test
	void blankNameIsRejectedBeforeReachingTheCatalog() {
		assertThat(mvc.post().uri("/api/v1/skills").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "  "}
						"""))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
		verifyNoInteractions(catalog);
	}
}
