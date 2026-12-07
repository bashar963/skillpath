package dev.skillpath.skillgraph;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Immutable skill graph. Each skill has at most one parent, and a parent is read as a
 * prerequisite: you learn SQL before PostgreSQL, JavaScript before React.js.
 *
 * <p>The graph is checked when it is built: ids and names (ignoring case) are unique, every
 * parent exists and there are no cycles. Adding a skill returns a new graph.
 */
public final class SkillGraph {

	private static final Comparator<Skill> BY_NAME =
			Comparator.comparing(Skill::name, String.CASE_INSENSITIVE_ORDER);

	private final Map<Integer, SkillDefinition> definitions;
	private final Map<String, Skill> skillsByName;
	private final Map<Integer, List<Skill>> childrenByParent;

	private SkillGraph(Collection<SkillDefinition> definitions) {
		this.definitions = definitions.stream()
				.collect(Collectors.toUnmodifiableMap(d -> d.skill().id(), Function.identity(),
						(a, b) -> {
							throw new IllegalArgumentException("Duplicate skill id " + a.skill().id());
						}));
		this.skillsByName = definitions.stream()
				.map(SkillDefinition::skill)
				.collect(Collectors.toUnmodifiableMap(s -> normalize(s.name()), Function.identity(),
						(a, b) -> {
							throw new IllegalArgumentException("Duplicate skill name '" + b.name() + "'");
						}));
		this.childrenByParent = definitions.stream()
				.filter(d -> !d.isRoot())
				.collect(Collectors.groupingBy(SkillDefinition::parentId,
						Collectors.mapping(SkillDefinition::skill,
								Collectors.collectingAndThen(Collectors.toList(),
										children -> children.stream().sorted(BY_NAME).toList()))));
		checkParentsExist();
		checkAcyclic();
	}

	static SkillGraph of(Collection<SkillDefinition> definitions) {
		return new SkillGraph(definitions);
	}

	/** For building small graphs by hand, mainly in tests of other features. */
	public static Builder builder() {
		return new Builder();
	}

	/** Returns a new graph with {@code definition} added; this graph is left unchanged. */
	SkillGraph with(SkillDefinition definition) {
		return new SkillGraph(Stream.concat(definitions.values().stream(), Stream.of(definition)).toList());
	}

	public int size() {
		return definitions.size();
	}

	/** All skills, sorted by name. */
	public List<Skill> skills() {
		return definitions.values().stream().map(SkillDefinition::skill).sorted(BY_NAME).toList();
	}

	public Optional<Skill> find(int id) {
		return Optional.ofNullable(definitions.get(id)).map(SkillDefinition::skill);
	}

	/** Exact name match, ignoring case and surrounding whitespace. Used to validate LLM output. */
	public Optional<Skill> findByName(String name) {
		return Optional.ofNullable(skillsByName.get(normalize(name)));
	}

	/** Like {@link #find(int)}, but an unknown id is an error the API answers with 404. */
	public Skill require(int id) {
		return definitionOf(id).skill();
	}

	/** Skills whose name contains {@code text}, ignoring case, sorted by name. */
	public List<Skill> search(String text) {
		var needle = normalize(text);
		return skills().stream().filter(s -> normalize(s.name()).contains(needle)).toList();
	}

	public Optional<Skill> parentOf(int id) {
		var definition = definitionOf(id);
		return definition.isRoot() ? Optional.empty() : find(definition.parentId());
	}

	/** The prerequisite chain of a skill, root first, not including the skill itself. */
	public List<Skill> prerequisitesOf(int id) {
		var chain = new ArrayList<Skill>();
		for (var parent = parentOf(id); parent.isPresent(); parent = parentOf(parent.get().id())) {
			chain.addFirst(parent.get());
		}
		return List.copyOf(chain);
	}

	/** Direct children of a skill, sorted by name. */
	public List<Skill> childrenOf(int id) {
		definitionOf(id);
		return childrenByParent.getOrDefault(id, List.of());
	}

	private void checkParentsExist() {
		for (var definition : definitions.values()) {
			if (!definition.isRoot() && !definitions.containsKey(definition.parentId())) {
				throw new IllegalArgumentException("Skill '%s' has unknown parent id %d"
						.formatted(definition.skill().name(), definition.parentId()));
			}
		}
	}

	/** With one parent per skill, a cycle shows up as a walk to the root that never ends. */
	private void checkAcyclic() {
		for (var definition : definitions.values()) {
			var steps = 0;
			for (var current = definition; !current.isRoot(); current = definitions.get(current.parentId())) {
				if (++steps > definitions.size()) {
					throw new IllegalArgumentException("Skill '%s' is part of a prerequisite cycle"
							.formatted(definition.skill().name()));
				}
			}
		}
	}

	private SkillDefinition definitionOf(int id) {
		var definition = definitions.get(id);
		if (definition == null) {
			throw new UnknownSkillException(id);
		}
		return definition;
	}

	private static String normalize(String name) {
		return name.strip().toLowerCase(Locale.ROOT);
	}

	public static final class Builder {

		private final List<SkillDefinition> definitions = new ArrayList<>();

		private Builder() {
		}

		public Builder root(Skill skill) {
			definitions.add(SkillDefinition.root(skill));
			return this;
		}

		public Builder child(Skill skill, int parentId) {
			definitions.add(SkillDefinition.child(skill, parentId));
			return this;
		}

		/** Checks the graph like {@link SkillGraph#of}; throws {@link IllegalArgumentException} if invalid. */
		public SkillGraph build() {
			return new SkillGraph(definitions);
		}
	}
}
