package dev.skillpath.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.anthropic.client.AnthropicClient;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.services.blocking.MessageService;
import java.net.SocketTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Every way the SDK can fail ends as an {@link LlmFailure}; none of them reaches the caller. */
class ClaudeLanguageModelTest {

	record Answer(String text) {
	}

	private static final LlmQuestion QUESTION = new LlmQuestion("test", "Be brief.", "Hello");
	private static final AgentProperties PROPERTIES = new AgentProperties(true, "claude-opus-5-5", "low", 8000,
			Duration.ofSeconds(25), Duration.ofSeconds(60));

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
				new LlmAnswer.Unavailable<Answer>(LlmFailure.TIMEOUT, "no answer within 25 s"));
		now.set(now.get().plusSeconds(30));
		assertThat(model.ask(QUESTION, Answer.class)).isEqualTo(
				new LlmAnswer.Unavailable<Answer>(LlmFailure.BACKING_OFF, "Claude did not answer in time"));
		verify(messages, times(1)).create(any(StructuredMessageCreateParams.class));

		now.set(now.get().plusSeconds(31));
		model.ask(QUESTION, Answer.class);
		verify(messages, times(2)).create(any(StructuredMessageCreateParams.class));
	}

	@Test
	void missingCredentialsAreNamedWithoutAnyKeyInTheMessage() {
		given(messages.create(any(StructuredMessageCreateParams.class)))
				.willThrow(new NoCredentialsException(List.of()));

		var answer = model.ask(QUESTION, Answer.class);

		assertThat(answer).isEqualTo(new LlmAnswer.Unavailable<Answer>(LlmFailure.NO_CREDENTIALS, "set ANTHROPIC_API_KEY"));
		assertThat(((LlmAnswer.Unavailable<Answer>) answer).describe())
				.isEqualTo("Anthropic credentials are missing or invalid (set ANTHROPIC_API_KEY)");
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
				new LlmAnswer.Unavailable<Answer>(LlmFailure.DISABLED, "skillpath.agent.enabled=false"));
	}
}
