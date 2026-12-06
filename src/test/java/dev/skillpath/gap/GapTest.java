package dev.skillpath.gap;

import static dev.skillpath.gap.TestGraph.DOCKER;
import static dev.skillpath.gap.TestGraph.GIT;
import static dev.skillpath.gap.TestGraph.GRAPH;
import static dev.skillpath.gap.TestGraph.JAVA;
import static dev.skillpath.gap.TestGraph.POSTGRESQL;
import static dev.skillpath.gap.TestGraph.SPRING_BOOT;
import static dev.skillpath.gap.TestGraph.SQL;
import static org.assertj.core.api.Assertions.assertThat;

import dev.skillpath.gap.Gap.CoveredSkill;
import dev.skillpath.gap.Gap.MissingSkill;
import dev.skillpath.profile.Goal;
import dev.skillpath.profile.Proficiency;
import dev.skillpath.profile.Profile;
import dev.skillpath.profile.ProfileSkill;
import dev.skillpath.skillgraph.Skill;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GapTest {

	private static final TargetSkills SPRING_AND_POSTGRES =
			new TargetSkills(List.of(SPRING_BOOT, POSTGRESQL), TargetSource.KEYWORDS, "test");

	@Test
	void targetsBringTheirPrerequisitesPrerequisitesFirst() {
		var gap = Gap.of(profile(), SPRING_AND_POSTGRES, GapAdjustments.NONE, GRAPH);

		assertThat(gap.missing()).containsExactly(
				missing(JAVA, GapKind.PREREQUISITE), missing(SQL, GapKind.PREREQUISITE),
				missing(POSTGRESQL, GapKind.TARGET), missing(SPRING_BOOT, GapKind.TARGET));
		assertThat(gap.covered()).isEmpty();
	}

	@Test
	void intermediateCountsAsKnownButBeginnerDoesNot() {
		var gap = Gap.of(profile(
						new ProfileSkill(SQL.id(), Proficiency.INTERMEDIATE, 3),
						new ProfileSkill(JAVA.id(), Proficiency.BEGINNER, 1)),
				SPRING_AND_POSTGRES, GapAdjustments.NONE, GRAPH);

		assertThat(gap.covered()).containsExactly(new CoveredSkill(SQL, Proficiency.INTERMEDIATE));
		assertThat(gap.missing()).first()
				.isEqualTo(new MissingSkill(JAVA, GapKind.PREREQUISITE, GapReason.BEGINNER_ONLY));
	}

	@Test
	void addedSkillsJoinWithTheirPrerequisitesAndRemovedSkillsLeave() {
		var adjustments = new GapAdjustments(Set.of(DOCKER.id(), SPRING_BOOT.id()), Set.of(SQL.id(), GIT.id()));

		var gap = Gap.of(profile(), SPRING_AND_POSTGRES, adjustments, GRAPH);

		assertThat(gap.missing()).extracting(MissingSkill::skill).containsExactly(DOCKER, JAVA, POSTGRESQL, SPRING_BOOT);
		assertThat(gap.missing()).filteredOn(m -> m.skill().equals(DOCKER))
				.extracting(MissingSkill::kind).containsExactly(GapKind.ADDED);
		assertThat(gap.missing()).filteredOn(m -> m.skill().equals(SPRING_BOOT))
				.extracting(MissingSkill::kind).as("a target stays a target when also added").containsExactly(GapKind.TARGET);
		assertThat(gap.removed()).containsExactly(GIT, SQL);
	}

	private static Profile profile(ProfileSkill... skills) {
		return new Profile(1, "Sam", 6, List.of(skills), new Goal.Stack(SPRING_BOOT.id()));
	}

	private static MissingSkill missing(Skill skill, GapKind kind) {
		return new MissingSkill(skill, kind, GapReason.NOT_IN_PROFILE);
	}
}
