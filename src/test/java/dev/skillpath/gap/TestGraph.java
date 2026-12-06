package dev.skillpath.gap;

import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import dev.skillpath.skillgraph.SkillOrigin;

/** A slice of the real catalog with the real ids, flattened where the full chain does not matter (C#). */
final class TestGraph {

	static final Skill SQL = skill(92, "SQL");
	static final Skill POSTGRESQL = skill(14, "PostgreSQL");
	static final Skill JAVA = skill(56, "Java");
	static final Skill SPRING_BOOT = skill(80, "Spring Boot");
	static final Skill JAVASCRIPT = skill(7, "JavaScript");
	static final Skill REACT = skill(9, "React.js");
	static final Skill API = skill(221, "API");
	static final Skill REST_API = skill(377, "REST API");
	static final Skill DOCKER = skill(13, "Docker");
	static final Skill GIT = skill(233, "Git");
	static final Skill CSHARP = skill(91, "C#");

	static final SkillGraph GRAPH = SkillGraph.builder()
			.root(SQL).child(POSTGRESQL, SQL.id())
			.root(JAVA).child(SPRING_BOOT, JAVA.id())
			.root(JAVASCRIPT).child(REACT, JAVASCRIPT.id())
			.root(API).child(REST_API, API.id())
			.root(DOCKER).root(GIT).root(CSHARP)
			.build();

	private TestGraph() {
	}

	private static Skill skill(int id, String name) {
		return new Skill(id, name, SkillOrigin.CATALOG);
	}
}
