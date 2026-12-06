package dev.skillpath.agent;

import java.util.ArrayList;
import java.util.List;

/** A {@link LanguageModel} for tests: gives one prepared answer and keeps the questions asked. */
public final class FakeLanguageModel implements LanguageModel {

	private final Object value;
	private final LlmFailure failure;
	private final List<LlmQuestion> questions = new ArrayList<>();

	private FakeLanguageModel(Object value, LlmFailure failure) {
		this.value = value;
		this.failure = failure;
	}

	public static FakeLanguageModel answering(Object value) {
		return new FakeLanguageModel(value, null);
	}

	public static FakeLanguageModel failing(LlmFailure failure) {
		return new FakeLanguageModel(null, failure);
	}

	@Override
	public <T> LlmAnswer<T> ask(LlmQuestion question, Class<T> answerType) {
		questions.add(question);
		if (failure != null) {
			return new LlmAnswer.Unavailable<>(failure, failure == LlmFailure.TIMEOUT ? "no answer within 25 s" : "");
		}
		return new LlmAnswer.Answered<>(answerType.cast(value), "claude-test");
	}

	public List<LlmQuestion> questions() {
		return List.copyOf(questions);
	}
}
