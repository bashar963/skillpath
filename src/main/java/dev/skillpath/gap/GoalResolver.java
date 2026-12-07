package dev.skillpath.gap;

import dev.skillpath.gap.GoalTemplates.RoleTemplate;
import dev.skillpath.profile.Goal;
import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Turns a goal into target skills without an LLM: a stack names its skill, a role is matched
 * against role templates, and both roles and projects contribute the skills their text names.
 * This is also the fallback whenever the LLM cannot answer.
 */
@Component
public class GoalResolver {

	/** Job words that end many aliases and tell no role from another. */
	private static final Pattern JOB_WORDS = Pattern.compile(" (developer|engineer|dev)$");

	private final GoalTemplates templates;

	public GoalResolver(GoalTemplates templates) {
		this.templates = templates;
	}

	public TargetSkills resolve(Goal goal, SkillGraph graph) {
		return switch (goal) {
			case Goal.Stack(var skillId) -> {
				var skill = graph.require(skillId);
				yield new TargetSkills(List.of(skill), TargetSource.STACK,
						"The goal is the %s stack.".formatted(skill.name()));
			}
			case Goal.Role(var title) -> role(title, graph);
			case Goal.Project(var description) -> project(description, graph);
		};
	}

	private TargetSkills role(String title, SkillGraph graph) {
		var mentioned = new SkillMentions(graph, templates.skillAliases()).in(title);
		return matchingTemplate(title)
				.map(template -> {
					var skills = new LinkedHashSet<Skill>(mentioned);
					template.skills().forEach(name -> skills.add(graph.findByName(name).orElseThrow()));
					return new TargetSkills(skills.stream().toList(), TargetSource.ROLE_TEMPLATE,
							"'%s' matched the %s role template%s.".formatted(title, template.role(),
									mentioned.isEmpty() ? "" : ", plus the skills the title names"));
				})
				.orElseGet(() -> fromMentions(mentioned, "role title"));
	}

	private TargetSkills project(String description, SkillGraph graph) {
		return fromMentions(new SkillMentions(graph, templates.skillAliases()).in(description), "project description");
	}

	private static TargetSkills fromMentions(List<Skill> mentioned, String where) {
		if (mentioned.isEmpty()) {
			return new TargetSkills(mentioned, TargetSource.NONE,
					"No skill or known role was found in the %s. Add target skills to the gap by hand.".formatted(where));
		}
		return new TargetSkills(mentioned, TargetSource.KEYWORDS, "Skills named in the %s.".formatted(where));
	}

	/**
	 * The template whose alias says most about the role, found as whole words in the title, if any.
	 * A job word every role shares ("developer", "engineer") is not evidence, so "full stack" beats
	 * "web developer" in "Full stack web developer". Equal evidence goes to the alias named first.
	 */
	private Optional<RoleTemplate> matchingTemplate(String title) {
		var words = " " + words(title) + " ";
		record Match(RoleTemplate template, int evidence, int position) {
		}
		return templates.roles().stream()
				.flatMap(template -> template.names()
						.map(GoalResolver::words)
						.filter(alias -> words.contains(" " + alias + " "))
						.map(alias -> new Match(template, JOB_WORDS.matcher(alias).replaceAll("").length(),
								words.indexOf(" " + alias + " "))))
				.max(Comparator.comparingInt(Match::evidence).thenComparing(Match::position, Comparator.reverseOrder()))
				.map(Match::template);
	}

	/** Lower case, with every run of punctuation and spaces turned into one space. */
	private static String words(String text) {
		return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}+#]+", " ").strip();
	}
}
