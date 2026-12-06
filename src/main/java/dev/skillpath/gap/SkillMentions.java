package dev.skillpath.gap;

import dev.skillpath.skillgraph.Skill;
import dev.skillpath.skillgraph.SkillGraph;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Finds the skills a piece of free text names, by skill name or alias, as whole words and
 * ignoring case. Longer names win: "REST API" is one mention, not also "API"; "PostgreSQL"
 * never counts as "SQL".
 */
final class SkillMentions {

	private record Term(String text, Skill skill, Pattern pattern) {
	}

	private final List<Term> terms;

	SkillMentions(SkillGraph graph, Map<String, List<String>> aliases) {
		this.terms = graph.skills().stream()
				.flatMap(skill -> Stream.concat(Stream.of(skill.name()),
						aliases.getOrDefault(skill.name(), List.of()).stream())
						.map(text -> new Term(text, skill, wholeWord(text))))
				.sorted(Comparator.comparingInt((Term t) -> t.text().length()).reversed()
						.thenComparing(Term::text))
				.toList();
	}

	/** Skills mentioned in {@code text}, in the order they first appear. */
	List<Skill> in(String text) {
		var remaining = new StringBuilder(text);
		var found = new TreeMap<Integer, Skill>();
		for (var term : terms) {
			var matcher = term.pattern().matcher(remaining);
			while (matcher.find()) {
				found.putIfAbsent(matcher.start(), term.skill());
				// Blank the match so a shorter term cannot match inside it.
				for (var i = matcher.start(); i < matcher.end(); i++) {
					remaining.setCharAt(i, ' ');
				}
			}
		}
		return List.copyOf(new LinkedHashSet<>(found.values()));
	}

	/** Not preceded by a letter or digit; not followed by a letter, digit, '+' or '#'. */
	private static Pattern wholeWord(String term) {
		return Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(term) + "(?![\\p{L}\\p{N}+#])",
				Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
	}
}
