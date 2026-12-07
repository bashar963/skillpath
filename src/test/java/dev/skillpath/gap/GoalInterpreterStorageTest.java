package dev.skillpath.gap;

import static dev.skillpath.gap.TestGraph.DOCKER;
import static dev.skillpath.gap.TestGraph.GRAPH;
import static dev.skillpath.gap.TestGraph.SPRING_BOOT;
import static org.assertj.core.api.Assertions.assertThat;

import dev.skillpath.agent.FakeLanguageModel;
import dev.skillpath.agent.LanguageModel;
import dev.skillpath.agent.LlmFailure;
import dev.skillpath.gap.GoalAnswer.PickedSkill;
import dev.skillpath.profile.Goal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Claude's reading of a goal, stored and read back against the real database. No transaction
 * surrounds the test, as none surrounds a request while Claude thinks: the stored skills, a lazy
 * collection, must still load.
 */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class GoalInterpreterStorageTest {

	private static final Goal BACKEND = new Goal.Role("Java backend developer");

	@Autowired
	private GoalInterpretationRepository readings;

	@Autowired
	private PlatformTransactionManager transactions;

	@Test
	void aStoredReadingIsReadBackOutsideAnyTransaction() {
		var stored = interpreter(FakeLanguageModel.answering(new GoalAnswer(List.of(
				new PickedSkill(SPRING_BOOT.id(), "Most Java backends you would join run on it."),
				new PickedSkill(DOCKER.id(), "Ship what you build.")), "A Java backend role.")))
				.targetsFor(BACKEND, GRAPH);

		var claudeDown = FakeLanguageModel.failing(LlmFailure.TIMEOUT);
		var readBack = interpreter(claudeDown).targetsFor(BACKEND, GRAPH);

		assertThat(readBack).isEqualTo(stored);
		assertThat(readBack.skills()).containsExactly(SPRING_BOOT, DOCKER);
		assertThat(claudeDown.questions()).isEmpty();
	}

	private GoalInterpreter interpreter(LanguageModel llm) {
		return new GoalInterpreter(llm, new GoalResolver(new GoalTemplates(List.of(), Map.of())), readings,
				transactions, Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC));
	}
}
