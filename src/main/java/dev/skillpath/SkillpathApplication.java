package dev.skillpath;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SkillpathApplication {

	public static void main(String[] args) {
		SpringApplication.run(SkillpathApplication.class, args);
	}

	/** The time source for every feature, so that tests can use a fixed clock. */
	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

}
