package dev.skillpath.progress;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ProgressConfiguration {

	/** When steps are done and plans accepted. A bean so that tests can use a fixed clock. */
	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}
}
