package dev.skillpath.agent;

import java.time.Duration;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under {@code skillpath.agent}. The API key is not one of them: the Anthropic SDK reads
 * it from the {@code ANTHROPIC_API_KEY} environment variable, so it never sits in a file.
 *
 * @param enabled   {@code false} makes every feature use its deterministic fallback
 * @param model     Claude model id
 * @param effort    how hard the model thinks; an unknown value stops the service at startup
 * @param maxTokens upper bound for one answer, thinking included
 * @param timeout   longest a user request waits for Claude; there are no retries, so this is the limit
 * @param backoff   after a failure of the service, how long calls are skipped before trying again
 */
@ConfigurationProperties("skillpath.agent")
public record AgentProperties(
		@DefaultValue("true") boolean enabled,
		@DefaultValue("claude-opus-5-5") String model,
		@DefaultValue("low") Effort effort,
		@DefaultValue("8000") long maxTokens,
		@DefaultValue("25s") Duration timeout,
		@DefaultValue("60s") Duration backoff) {

	/** The effort levels Claude accepts, bound case-insensitively from {@code low} to {@code max}. */
	public enum Effort {
		LOW, MEDIUM, HIGH, XHIGH, MAX;

		/** The value the API expects, such as {@code low}. */
		String apiValue() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
