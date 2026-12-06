package dev.skillpath.skillgraph;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class SkillGraphTest {

	private static final Skill JAVASCRIPT = catalog(7, "JavaScript");
	private static final Skill TYPESCRIPT = catalog(26, "TypeScript");
	private static final Skill REACT = catalog(9, "React.js");
	private static final Skill NEXT = catalog(16, "Next.js");
	private static final Skill SQL = catalog(92, "SQL");

	private final SkillGraph graph = SkillGraph.of(List.of(
			SkillDefinition.root(JAVASCRIPT),
			SkillDefinition.child(TYPESCRIPT, 7),
			SkillDefinition.child(REACT, 7),
			SkillDefinition.child(NEXT, 9),
			SkillDefinition.root(SQL)));

	@Test
	void prerequisitesAreTheParentChainRootFirst() {
		assertThat(graph.prerequisitesOf(NEXT.id())).containsExactly(JAVASCRIPT, REACT);
		assertThat(graph.prerequisitesOf(JAVASCRIPT.id())).isEmpty();
	}

	@Test
	void childrenAreSortedByName() {
		assertThat(graph.childrenOf(JAVASCRIPT.id())).containsExactly(REACT, TYPESCRIPT);
		assertThat(graph.childrenOf(SQL.id())).isEmpty();
	}

	@Test
	void parentOfARootIsEmpty() {
		assertThat(graph.parentOf(REACT.id())).contains(JAVASCRIPT);
		assertThat(graph.parentOf(SQL.id())).isEmpty();
	}

	@Test
	void findsByNameIgnoringCaseAndWhitespace() {
		assertThat(graph.findByName("  react.JS ")).contains(REACT);
		assertThat(graph.findByName("React")).isEmpty();
	}

	@Test
	void searchMatchesPartOfTheName() {
		assertThat(graph.search("script")).containsExactly(JAVASCRIPT, TYPESCRIPT);
	}

	@Test
	void unknownIdIsAnError() {
		assertThat(graph.find(404)).isEmpty();
		assertThatThrownBy(() -> graph.prerequisitesOf(404)).isInstanceOf(UnknownSkillException.class);
	}

	@Test
	void addingASkillLeavesTheOriginalGraphUnchanged() {
		var hooks = new Skill(100_000, "React Hooks", SkillOrigin.CUSTOM);

		var extended = graph.with(SkillDefinition.child(hooks, REACT.id()));

		assertThat(extended.prerequisitesOf(hooks.id())).containsExactly(JAVASCRIPT, REACT);
		assertThat(extended.size()).isEqualTo(graph.size() + 1);
		assertThat(graph.find(hooks.id())).isEmpty();
	}

	@Test
	void rejectsDuplicateIds() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> graph.with(SkillDefinition.root(catalog(7, "Elm"))))
				.withMessageContaining("id 7");
	}

	@Test
	void rejectsDuplicateNamesIgnoringCase() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> graph.with(SkillDefinition.root(catalog(1, "sql"))))
				.withMessageContaining("name");
	}

	@Test
	void rejectsUnknownParents() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> graph.with(SkillDefinition.child(catalog(1, "Elm"), 999)))
				.withMessageContaining("unknown parent id 999");
	}

	@Test
	void rejectsCycles() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> SkillGraph.of(List.of(
						SkillDefinition.child(catalog(1, "Chicken"), 2),
						SkillDefinition.child(catalog(2, "Egg"), 1))))
				.withMessageContaining("cycle");
	}

	private static Skill catalog(int id, String name) {
		return new Skill(id, name, SkillOrigin.CATALOG);
	}
}
