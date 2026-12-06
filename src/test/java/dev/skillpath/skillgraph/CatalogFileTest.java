package dev.skillpath.skillgraph;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

class CatalogFileTest {

	private final SkillGraph graph =
			SkillGraph.of(CatalogFile.read(JsonMapper.builder().build(), new ClassPathResource("skills.json")));

	@Test
	void theChallengeCatalogIsAValidGraph() {
		assertThat(graph.size()).isEqualTo(100);
		assertThat(graph.skills()).allMatch(skill -> skill.origin() == SkillOrigin.CATALOG);
	}

	@Test
	void parentsBecomePrerequisites() {
		var postgres = graph.findByName("PostgreSQL").orElseThrow();

		assertThat(graph.prerequisitesOf(postgres.id())).extracting(Skill::name).containsExactly("SQL");
	}
}
