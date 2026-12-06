package dev.skillpath.gap;

import static dev.skillpath.gap.TestGraph.CSHARP;
import static dev.skillpath.gap.TestGraph.GRAPH;
import static dev.skillpath.gap.TestGraph.JAVA;
import static dev.skillpath.gap.TestGraph.JAVASCRIPT;
import static dev.skillpath.gap.TestGraph.POSTGRESQL;
import static dev.skillpath.gap.TestGraph.REACT;
import static dev.skillpath.gap.TestGraph.REST_API;
import static dev.skillpath.gap.TestGraph.SPRING_BOOT;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SkillMentionsTest {

	private final SkillMentions mentions = new SkillMentions(GRAPH,
			Map.of("React.js", List.of("React"), "PostgreSQL", List.of("Postgres")));

	@Test
	void findsSkillsInOrderOfFirstMention() {
		assertThat(mentions.in("A REST API in spring boot, stored in PostgreSQL"))
				.containsExactly(REST_API, SPRING_BOOT, POSTGRESQL);
	}

	@Test
	void longerNamesWinOverTheNamesInsideThem() {
		assertThat(mentions.in("JavaScript and PostgreSQL")).containsExactly(JAVASCRIPT, POSTGRESQL);
		assertThat(mentions.in("REST API")).containsExactly(REST_API);
	}

	@Test
	void matchesAliasesAndSymbolNames() {
		assertThat(mentions.in("React front end, C# back end on Postgres"))
				.containsExactly(REACT, CSHARP, POSTGRESQL);
	}

	@Test
	void ignoresPartsOfOtherWords() {
		assertThat(mentions.in("Javanese restaurant, a gitter bot")).isEmpty();
		assertThat(mentions.in("Java.")).containsExactly(JAVA);
	}
}
