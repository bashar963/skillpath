package dev.skillpath.agent;

/**
 * The one way features talk to an LLM. An implementation never throws: every failure comes back
 * as {@link LlmAnswer.Unavailable} with its reason, so the caller can fall back to its
 * deterministic logic and say why.
 */
public interface LanguageModel {

	/**
	 * Asks one question and expects an answer shaped like {@code answerType}, a record whose
	 * components become the JSON schema the model must follow.
	 */
	<T> LlmAnswer<T> ask(LlmQuestion question, Class<T> answerType);
}
