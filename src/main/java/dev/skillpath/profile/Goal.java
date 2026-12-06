package dev.skillpath.profile;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * What a user wants to reach. The brief names three kinds of goal; each needs different work
 * to turn into target skills (see the gap analysis), so they are separate variants.
 *
 * <p>On the wire the variant is chosen by a {@code type} field: {@code role}, {@code project}
 * or {@code stack}.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
		@JsonSubTypes.Type(value = Goal.Role.class, name = "role"),
		@JsonSubTypes.Type(value = Goal.Project.class, name = "project"),
		@JsonSubTypes.Type(value = Goal.Stack.class, name = "stack")
})
public sealed interface Goal {

	/** A job to grow into, for example "Backend developer". */
	record Role(@NotBlank @Size(max = 100) String title) implements Goal {
	}

	/** Something to build, described in free text. */
	record Project(@NotBlank @Size(max = 2000) String description) implements Goal {
	}

	/** A stack to learn, named by its skill in the graph, for example Spring Boot. */
	record Stack(@Positive int skillId) implements Goal {
	}
}
