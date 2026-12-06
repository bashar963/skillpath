package dev.skillpath;

import static org.assertj.core.api.Assertions.assertThat;

import dev.skillpath.skillgraph.NewCustomSkill;
import dev.skillpath.skillgraph.SkillCatalog;
import dev.skillpath.skillgraph.SkillOrigin;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:skillpath-test;DB_CLOSE_DELAY=-1")
class SkillpathApplicationTests {

	@Autowired
	private SkillCatalog catalog;

	@Test
	void customSkillIsStoredAndJoinsTheCatalogGraph() {
		var sql = catalog.graph().findByName("SQL").orElseThrow();

		var custom = catalog.addCustomSkill(new NewCustomSkill("Query tuning", sql.id()));

		assertThat(custom.id()).isGreaterThanOrEqualTo(100_000);
		assertThat(custom.origin()).isEqualTo(SkillOrigin.CUSTOM);
		assertThat(catalog.graph().size()).isEqualTo(101);
		assertThat(catalog.graph().prerequisitesOf(custom.id())).containsExactly(sql);
	}
}
