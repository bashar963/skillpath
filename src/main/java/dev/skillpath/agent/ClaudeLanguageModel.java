package dev.skillpath.agent;

import com.anthropic.client.AnthropicClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.CredentialResolutionException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.errors.OverloadedException;
import com.anthropic.errors.PaymentRequiredException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredOutputConfig;
import java.io.InterruptedIOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Asks Claude through the official Anthropic Java SDK with structured output, so the answer is
 * parsed into the requested record or reported as malformed. Every SDK exception is turned into
 * an {@link LlmFailure}; nothing is thrown to the caller.
 *
 * <p>Users get a plain reason; the API's own message, the request id and what to do about it go to
 * the log. After a failure that would hit every call (timeout, network, rate limit, credentials,
 * credit), calls are skipped for {@link AgentProperties#backoff()}, so a Claude outage costs users
 * one timeout, not one per request.
 */
class ClaudeLanguageModel implements LanguageModel, AutoCloseable {

	private static final Logger log = LoggerFactory.getLogger(ClaudeLanguageModel.class);

	private record LastFailure(LlmFailure failure, Instant at) {
	}

	private final AnthropicClient client;
	private final AgentProperties properties;
	private final Clock clock;
	private final AtomicReference<LastFailure> lastFailure = new AtomicReference<>();

	ClaudeLanguageModel(AnthropicClient client, AgentProperties properties, Clock clock) {
		this.client = client;
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	public <T> LlmAnswer<T> ask(LlmQuestion question, Class<T> answerType) {
		var recent = lastFailure.get();
		if (recent != null && clock.instant().isBefore(recent.at().plus(properties.backoff()))) {
			return new LlmAnswer.Unavailable<>(LlmFailure.BACKING_OFF, recent.failure().description());
		}
		var started = clock.instant();
		var answer = call(question, answerType);
		var millis = Duration.between(started, clock.instant()).toMillis();
		switch (answer) {
			case LlmAnswer.Answered<T> _ -> {
				lastFailure.set(null);
				log.info("LLM {} answered in {} ms", question.purpose(), millis);
			}
			case LlmAnswer.Unavailable<T>(var failure, var detail) -> {
				if (failure.affectsEveryCall()) {
					lastFailure.set(new LastFailure(failure, clock.instant()));
				}
				log.warn("LLM {} failed after {} ms: {} {}", question.purpose(), millis, failure, detail);
			}
		}
		return answer;
	}

	private <T> LlmAnswer<T> call(LlmQuestion question, Class<T> answerType) {
		var params = StructuredMessageCreateParams.<T>builder()
				.model(properties.model())
				.maxTokens(properties.maxTokens())
				.system(question.system())
				.addUserMessage(question.user())
				.outputConfig(StructuredOutputConfig.<T>builder()
						.format(answerType)
						.effort(OutputConfig.Effort.of(properties.effort().apiValue()))
						.build())
				.build();
		try {
			var message = client.messages().create(params);
			var stop = message.stopReason().orElse(StopReason.END_TURN);
			if (stop.equals(StopReason.REFUSAL)) {
				return unavailable(LlmFailure.REFUSED, message.stopDetails()
						.flatMap(details -> details.category()).map(Object::toString).orElse(""));
			}
			if (stop.equals(StopReason.MAX_TOKENS)) {
				return unavailable(LlmFailure.TRUNCATED, "more than %d tokens".formatted(properties.maxTokens()));
			}
			return message.content().stream()
					.flatMap(block -> block.text().stream())
					.findFirst()
					.<LlmAnswer<T>>map(text -> new LlmAnswer.Answered<>(text.text(), properties.model()))
					.orElseGet(() -> unavailable(LlmFailure.MALFORMED, "no text in the answer"));
		}
		catch (NoCredentialsException | CredentialResolutionException ex) {
			log.warn("No Claude credentials: set ANTHROPIC_API_KEY or run `ant auth login`, then restart");
			return unavailable(LlmFailure.NO_CREDENTIALS, "");
		}
		catch (AnthropicServiceException ex) {
			var failure = failureOf(ex);
			log.warn("Claude API refused the call: HTTP {} {}: {} (request {}){}", ex.statusCode(),
					ex.type().map(Object::toString).orElse(""), ex.apiMessage().orElse("no message"),
					ex.requestId().orElse("unknown"), hint(failure));
			return unavailable(failure, "");
		}
		catch (AnthropicIoException ex) {
			if (ex.getCause() instanceof InterruptedIOException) {
				return unavailable(LlmFailure.TIMEOUT, "more than " + readable(properties.timeout()));
			}
			log.warn("Claude could not be reached: {}", ex.getMessage());
			return unavailable(LlmFailure.NETWORK, "");
		}
		catch (AnthropicInvalidDataException ex) {
			log.warn("Claude's answer did not parse as {}: {}", answerType.getSimpleName(), ex.getMessage());
			return unavailable(LlmFailure.MALFORMED, "");
		}
		catch (AnthropicException ex) {
			log.warn("Claude call failed", ex);
			return unavailable(LlmFailure.API_ERROR, "");
		}
	}

	/**
	 * What an error from the API means for users. A low credit balance comes back as a 400 whose
	 * message says so, which no status or type tells apart from a bad request.
	 */
	private static LlmFailure failureOf(AnthropicServiceException ex) {
		return switch (ex) {
			case UnauthorizedException _, PermissionDeniedException _ -> LlmFailure.NO_CREDENTIALS;
			case PaymentRequiredException _ -> LlmFailure.OUT_OF_CREDIT;
			case BadRequestException bad when bad.apiMessage().orElse("").contains("credit balance") ->
					LlmFailure.OUT_OF_CREDIT;
			case RateLimitException _ -> LlmFailure.RATE_LIMITED;
			case OverloadedException _ -> LlmFailure.UNAVAILABLE;
			default -> ex.statusCode() >= 500 ? LlmFailure.UNAVAILABLE : LlmFailure.API_ERROR;
		};
	}

	/** What the operator can do about it, for the log. */
	private String hint(LlmFailure failure) {
		return switch (failure) {
			case NO_CREDENTIALS -> ". Check ANTHROPIC_API_KEY, or that the key may use " + properties.model();
			case OUT_OF_CREDIT -> ". Add credit in the Claude Console under Billing";
			case API_ERROR -> ". The request is wrong: this is a bug in skillpath";
			case RATE_LIMITED, UNAVAILABLE -> ". Claude is asked again after the pause";
			case DISABLED, TIMEOUT, NETWORK, REFUSED, TRUNCATED, MALFORMED, BACKING_OFF -> "";
		};
	}

	/** Spring calls this on shutdown, which frees the HTTP client's threads and connections. */
	@Override
	public void close() {
		client.close();
	}

	private static String readable(Duration duration) {
		return duration.toSeconds() > 0 ? duration.toSeconds() + " s" : duration.toMillis() + " ms";
	}

	private static <T> LlmAnswer<T> unavailable(LlmFailure failure, String detail) {
		return new LlmAnswer.Unavailable<>(failure, detail);
	}
}
