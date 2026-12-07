package dev.skillpath.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.errors.OverloadedException;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.services.blocking.MessageService;
import java.net.SocketTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Every way the SDK can fail ends as an {@link LlmFailure}; none of them reaches the caller. */
class ClaudeLanguageModelTest {

	record Answer(String text) {
	}

	private static final LlmQuestion QUESTION = new LlmQuestion("test", "Be brief.", "Hello");
	private static final AgentProperties PROPERTIES = new AgentProperties(true, "claude-opus-5-5",
			AgentProperties.Effort.LOW, 8000, Duration.ofSeconds(25), Duration.ofSeconds(60));

	private final MessageService messages = mock(MessageService.class);
	private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-06T10:00:00Z"));
	private ClaudeLanguageModel model;

	@BeforeEach
	void setUp() {
		var client = mock(AnthropicClient.class);
		given(client.messages()).willReturn(messages);
		var clock = new Clock() {
			@Override
			public Instant instant() {
				return now.get();
			}

			@Override
			public java.time.ZoneId getZone() {
				return ZoneOffset.UTC;
			}

			@Override
			public Clock withZone(java.time.ZoneId zone) {
				return this;
			}
		};
		model = new ClaudeLanguageModel(client, PROPERTIES, clock);
	}

	@Test
	void aTimeoutIsReportedThenCallsPauseForTheBackoff() {
		given(messages.create(any(StructuredMessageCreateParams.class)))
				.willThrow(new AnthropicIoException("Request timed out", new SocketTimeoutException("timeout")));

		assertThat(model.ask(QUESTION, Answer.class)).isEqualTo(
				new LlmAnswer.Unavailable<Answer>(LlmFailure.TIMEOUT, "more than 25 s"));
		now.set(now.get().plusSeconds(30));
		assertThat(model.ask(QUESTION, Answer.class)).isEqualTo(
				new LlmAnswer.Unavailable<Answer>(LlmFailure.BACKING_OFF, "Claude took too long to answer"));
		assertThat(((LlmAnswer.Unavailable<Answer>) model.ask(QUESTION, Answer.class)).describe())
				.isEqualTo("Claude took too long to answer; Claude is tried again shortly");
		verify(messages, times(1)).create(any(StructuredMessageCreateParams.class));

		now.set(now.get().plusSeconds(31));
		model.ask(QUESTION, Answer.class);
		verify(messages, times(2)).create(any(StructuredMessageCreateParams.class));
	}

	@Test
	void missingCredentialsAreExplainedWithoutSettingsOrKeys() {
		given(messages.create(any(StructuredMessageCreateParams.class)))
				.willThrow(new NoCredentialsException(List.of()));

		var answer = model.ask(QUESTION, Answer.class);

		assertThat(answer).isEqualTo(new LlmAnswer.Unavailable<Answer>(LlmFailure.NO_CREDENTIALS, ""));
		assertThat(((LlmAnswer.Unavailable<Answer>) answer).describe())
				.isEqualTo("this service is not connected to Claude");
	}

	@Test
	void aLowCreditBalanceIsToldApartFromABadRequestAndPausesCalls() {
		given(messages.create(any(StructuredMessageCreateParams.class))).willThrow(BadRequestException.builder()
				.headers(Headers.builder().build())
				.body(apiError("invalid_request_error",
						"Your credit balance is too low to access the Anthropic API."))
				.build());

		var answer = model.ask(QUESTION, Answer.class);

		assertThat(answer).isEqualTo(new LlmAnswer.Unavailable<Answer>(LlmFailure.OUT_OF_CREDIT, ""));
		assertThat(((LlmAnswer.Unavailable<Answer>) answer).describe())
				.isEqualTo("the Claude account behind this service is out of credit");
		model.ask(QUESTION, Answer.class);
		verify(messages, times(1)).create(any(StructuredMessageCreateParams.class));
	}

	@Test
	void anyOtherBadRequestIsTurnedDownAndItsMessageStaysInTheLog() {
		given(messages.create(any(StructuredMessageCreateParams.class))).willThrow(BadRequestException.builder()
				.headers(Headers.builder().build())
				.body(apiError("invalid_request_error", "max_tokens: too large"))
				.build());

		var answer = (LlmAnswer.Unavailable<Answer>) model.ask(QUESTION, Answer.class);

		assertThat(answer.failure()).isEqualTo(LlmFailure.API_ERROR);
		assertThat(answer.describe()).isEqualTo("Claude turned the request down").doesNotContain("max_tokens");
	}

	@Test
	void anOverloadedServiceIsUnavailable() {
		given(messages.create(any(StructuredMessageCreateParams.class))).willThrow(OverloadedException.builder()
				.statusCode(529)
				.headers(Headers.builder().build())
				.body(apiError("overloaded_error", "Overloaded"))
				.build());

		assertThat(model.ask(QUESTION, Answer.class))
				.isEqualTo(new LlmAnswer.Unavailable<Answer>(LlmFailure.UNAVAILABLE, ""));
	}

	private static JsonValue apiError(String type, String message) {
		return JsonValue.from(Map.of("type", "error", "error", Map.of("type", type, "message", message)));
	}

	@Test
	void anAnswerThatDoesNotParseIsMalformedAndDoesNotPauseOtherCalls() {
		given(messages.create(any(StructuredMessageCreateParams.class)))
				.willThrow(new AnthropicInvalidDataException("bad json", null));

		assertThat(model.ask(QUESTION, Answer.class)).isEqualTo(
				new LlmAnswer.Unavailable<Answer>(LlmFailure.MALFORMED, ""));
		model.ask(QUESTION, Answer.class);
		verify(messages, times(2)).create(any(StructuredMessageCreateParams.class));
	}

	@Test
	void turnedOffMeansNoCallAtAll() {
		assertThat(new DisabledLanguageModel().ask(QUESTION, Answer.class)).isEqualTo(
				new LlmAnswer.Unavailable<Answer>(LlmFailure.DISABLED, ""));
	}
}
