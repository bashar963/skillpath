package dev.skillpath.agent;

/** Why the LLM gave no usable answer. Each one makes the caller use its deterministic fallback. */
public enum LlmFailure {

	DISABLED("the LLM is turned off"),
	NO_CREDENTIALS("Anthropic credentials are missing or invalid"),
	TIMEOUT("Claude did not answer in time"),
	NETWORK("Claude could not be reached"),
	RATE_LIMITED("Claude's rate limit was reached"),
	API_ERROR("the Claude API returned an error"),
	REFUSED("Claude declined to answer"),
	TRUNCATED("Claude's answer was cut off"),
	MALFORMED("Claude's answer did not match the expected shape"),
	/** Not asked: an earlier call failed moments ago, so this one would most likely fail too. */
	BACKING_OFF("Claude failed moments ago, so it was not asked again yet");

	private final String description;

	LlmFailure(String description) {
		this.description = description;
	}

	public String description() {
		return description;
	}

	/** Failures of the service rather than of one question: worth a pause before asking again. */
	boolean affectsEveryCall() {
		return switch (this) {
			case NO_CREDENTIALS, TIMEOUT, NETWORK, RATE_LIMITED, API_ERROR -> true;
			case DISABLED, REFUSED, TRUNCATED, MALFORMED, BACKING_OFF -> false;
		};
	}
}
