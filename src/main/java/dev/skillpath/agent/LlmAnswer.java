package dev.skillpath.agent;

/** What came back from the LLM: a parsed answer, or the reason there is none. */
public sealed interface LlmAnswer<T> {

	/** The model answered in the requested shape. The caller still checks the content. */
	record Answered<T>(T value, String model) implements LlmAnswer<T> {
	}

	/**
	 * No usable answer. {@code detail} adds to the failure's description for the same readers,
	 * such as "more than 25 s"; it never holds keys, settings or the API's own error text. While
	 * calls pause after a failure, {@code detail} is that failure's description.
	 */
	record Unavailable<T>(LlmFailure failure, String detail) implements LlmAnswer<T> {

		/** The reason for people, to follow "Claude was not used because". */
		public String describe() {
			if (failure == LlmFailure.BACKING_OFF) {
				return detail + "; Claude is tried again shortly";
			}
			return failure.description() + (detail.isBlank() ? "" : " (" + detail + ")");
		}
	}
}
