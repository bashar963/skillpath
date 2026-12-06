package dev.skillpath.path;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/** The shape Claude must answer in when coaching a path. */
record CoachAnswer(
		@JsonPropertyDescription("Advice for each step you were asked about.")
		List<StepAdvice> steps) {

	record StepAdvice(
			@JsonPropertyDescription("The skill id of the step.")
			int skillId,
			@JsonPropertyDescription("What this learner should focus on, in one or two sentences, using what they already know.")
			String focus,
			@JsonPropertyDescription("Realistic hours for this learner to reach a working, intermediate level.")
			int hours) {
	}
}
