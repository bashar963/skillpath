package dev.skillpath.gap;

import dev.skillpath.skillgraph.SkillCatalog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
class GapConfiguration {

	@Bean
	GoalTemplates goalTemplates(JsonMapper jsonMapper, @Value("classpath:goal-templates.json") Resource file,
			SkillCatalog catalog) {
		return GoalTemplates.read(jsonMapper, file).checkedAgainst(catalog.graph());
	}
}
