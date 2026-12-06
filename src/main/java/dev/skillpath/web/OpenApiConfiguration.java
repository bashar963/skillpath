package dev.skillpath.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Title and summary for the generated OpenAPI document (D8). springdoc builds the paths and
 * schemas from the controllers and records; Swagger UI serves them at {@code /swagger-ui.html}.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

	@Bean
	OpenAPI skillpathApi() {
		return new OpenAPI().info(new Info()
				.title("skillpath API")
				.version("v1")
				.description("Builds learning paths into an unfamiliar stack from a skill profile and a goal."));
	}
}
