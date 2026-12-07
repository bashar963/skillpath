package dev.skillpath.agent;

/**
 * Why the LLM gave no usable answer. Each one makes the caller use its deterministic fallback.
 * The description is written for the people using the service, to follow "Claude was not used
 * because"; what an operator needs to fix it goes to the log instead.
 */
public enum LlmFailure {

	DISABLED("Claude is switched off for this service"),
	NO_CREDENTIALS("this service is not connected to Claude"),
	OUT_OF_CREDIT("the Claude account behind this service is out of credit"),
	TIMEOUT("Claude took too long to answer"),
	NETWORK("Claude could not be reached"),
	RATE_LIMITED("Claude is busy right now"),
	UNAVAILABLE("Claude is having problems right now"),
	API_ERROR("Claude turned the request down"),
	REFUSED("Claude declined to answer this one"),
	TRUNCATED("Claude's answer was too long to use"),
	MALFORMED("Claude's answer was not in the shape the service asked for"),
	/** Not asked: an earlier call failed moments ago, so this one would most likely fail too. */
	BACKING_OFF("Claude failed moments ago and was not asked again yet");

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
			case NO_CREDENTIALS, OUT_OF_CREDIT, TIMEOUT, NETWORK, RATE_LIMITED, UNAVAILABLE, API_ERROR -> true;
			case DISABLED, REFUSED, TRUNCATED, MALFORMED, BACKING_OFF -> false;
		};
	}
}
