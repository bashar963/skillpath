package dev.skillpath.gap;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/** The shape Claude must answer a goal in. The SDK turns it into the JSON schema of the request. */
record GoalAnswer(
		@JsonPropertyDescription("Skills the goal needs directly, most important first. Prerequisites are added by the system.")
		List<PickedSkill> skills,
		@JsonPropertyDescription("One plain sentence on how you read the goal.")
		String summary) {

	record PickedSkill(
			@JsonPropertyDescription("The id of the skill in the catalog.")
			int skillId,
			@JsonPropertyDescription("Why the goal needs this skill, in one short sentence addressed to the learner.")
			String reason) {
	}
}
