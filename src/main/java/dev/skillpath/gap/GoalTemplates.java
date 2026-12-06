package dev.skillpath.gap;

import dev.skillpath.skillgraph.SkillGraph;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.core.io.Resource;
import tools.jackson.databind.json.JsonMapper;

/**
 * The deterministic knowledge used to turn a goal into skills, read from
 * {@code goal-templates.json}: skill lists for common roles, and other names people use for
 * skills ("Postgres" for PostgreSQL). Every skill name must exist in the catalog.
 */
record GoalTemplates(List<RoleTemplate> roles, Map<String, List<String>> skillAliases) {

	/**
	 * @param role    the name shown to users
	 * @param aliases words that select this role in a goal title, lower case
	 * @param skills  catalog skill names the role needs
	 */
	record RoleTemplate(String role, List<String> aliases, List<String> skills) {

		RoleTemplate {
			aliases = List.copyOf(aliases);
			skills = List.copyOf(skills);
		}

		/** The role's own name counts as an alias. */
		Stream<String> names() {
			return Stream.concat(Stream.of(role), aliases.stream());
		}
	}

	GoalTemplates {
		roles = List.copyOf(roles);
		skillAliases = Map.copyOf(skillAliases);
	}

	static GoalTemplates read(JsonMapper jsonMapper, Resource resource) {
		try (InputStream in = resource.getInputStream()) {
			return jsonMapper.readValue(in, GoalTemplates.class);
		}
		catch (IOException e) {
			throw new UncheckedIOException("Cannot read goal templates " + resource, e);
		}
	}

	/** Fails fast at startup, so a typo in the file cannot silently drop a skill from a gap. */
	GoalTemplates checkedAgainst(SkillGraph graph) {
		var unknown = Stream.concat(roles.stream().flatMap(r -> r.skills().stream()), skillAliases.keySet().stream())
				.distinct()
				.filter(name -> graph.findByName(name).isEmpty())
				.sorted()
				.toList();
		if (!unknown.isEmpty()) {
			throw new IllegalStateException("goal-templates.json names skills not in the catalog: " + unknown);
		}
		return this;
	}
}
