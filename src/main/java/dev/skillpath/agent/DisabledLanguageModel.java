package dev.skillpath.agent;

/** Used when {@code skillpath.agent.enabled=false}: every feature answers deterministically. */
class DisabledLanguageModel implements LanguageModel {

	@Override
	public <T> LlmAnswer<T> ask(LlmQuestion question, Class<T> answerType) {
		return new LlmAnswer.Unavailable<>(LlmFailure.DISABLED, "skillpath.agent.enabled=false");
	}
}
