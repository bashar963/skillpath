package dev.skillpath.agent;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AgentProperties.class)
class AgentConfiguration {

	/**
	 * Claude unless turned off. Credentials come from the environment ({@code ANTHROPIC_API_KEY});
	 * if there are none, each call reports {@link LlmFailure#NO_CREDENTIALS} and the features
	 * fall back, so the service still starts and works without a key.
	 */
	@Bean
	LanguageModel languageModel(AgentProperties properties, Clock clock) {
		if (!properties.enabled()) {
			return new DisabledLanguageModel();
		}
		var client = AnthropicOkHttpClient.builder()
				.fromEnv()
				.timeout(properties.timeout())
				.maxRetries(0)
				.build();
		return new ClaudeLanguageModel(client, properties, clock);
	}
}
