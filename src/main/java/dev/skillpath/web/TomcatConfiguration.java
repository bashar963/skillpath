package dev.skillpath.web;

import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tomcat 11.0.27 rejects requests whose {@code Accept-Language} header lists more than 10
 * locales, before any controller runs. Browsers set up with many languages send more than
 * that, so every page failed with a 500. Spring Boot has no property for the limit.
 */
@Configuration(proxyBeanMethods = false)
class TomcatConfiguration {

	private static final int MAX_LOCALE_COUNT = 100;

	@Bean
	WebServerFactoryCustomizer<TomcatServletWebServerFactory> acceptManyLocales() {
		return factory -> factory.addConnectorCustomizers(connector -> connector.setMaxLocaleCount(MAX_LOCALE_COUNT));
	}
}
