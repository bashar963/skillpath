package dev.skillpath.agent;

/** What came back from the LLM: a parsed answer, or the reason there is none. */
public sealed interface LlmAnswer<T> {

	/** The model answered in the requested shape. The caller still checks the content. */
	record Answered<T>(T value, String model) implements LlmAnswer<T> {
	}

	/** No usable answer; {@code detail} is safe to show to users. */
	record Unavailable<T>(LlmFailure failure, String detail) implements LlmAnswer<T> {

		/** One sentence for people, for example "Claude did not answer within 25 seconds". */
		public String describe() {
			return failure.description() + (detail.isBlank() ? "" : " (" + detail + ")");
		}
	}
}
