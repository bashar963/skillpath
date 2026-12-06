package dev.skillpath.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ProfileEntityTest {

	private static final ProfileSkill KOTLIN = new ProfileSkill(124, Proficiency.EXPERT, 6);

	static List<Goal> goals() {
		return List.of(new Goal.Role("Backend developer"), new Goal.Project("A REST API for a book club"),
				new Goal.Stack(80));
	}

	@ParameterizedTest
	@MethodSource("goals")
	void everyGoalVariantSurvivesTheRoundTrip(Goal goal) {
		var entity = new ProfileEntity("Sam", 6, List.of(KOTLIN), goal);

		assertThat(entity.goal()).isEqualTo(goal);
	}

	@Test
	void ratingASkillAgainReplacesTheOldRating() {
		var entity = new ProfileEntity("Sam", 6, List.of(new ProfileSkill(92, Proficiency.BEGINNER, 1)), goals().getFirst());

		entity.putSkill(new ProfileSkill(92, Proficiency.ADVANCED, 4));

		assertThat(entity.skills()).containsExactly(new ProfileSkill(92, Proficiency.ADVANCED, 4));
	}

	@Test
	void removingASkillKeepsTheOthers() {
		var entity = new ProfileEntity("Sam", 6, List.of(KOTLIN, new ProfileSkill(233, Proficiency.ADVANCED, 6)),
				goals().getFirst());

		entity.removeSkill(233);

		assertThat(entity.skills()).containsExactly(KOTLIN);
	}
}
