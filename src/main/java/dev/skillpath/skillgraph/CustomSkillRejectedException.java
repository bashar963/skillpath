package dev.skillpath.skillgraph;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** A custom skill that cannot join the graph. Rendered by Spring MVC as a {@code ProblemDetail}. */
public class CustomSkillRejectedException extends ErrorResponseException {

	private CustomSkillRejectedException(HttpStatus status, String title, String detail) {
		super(status, problem(status, title, detail), null);
	}

	static CustomSkillRejectedException duplicateName(Skill existing) {
		return new CustomSkillRejectedException(HttpStatus.CONFLICT, "Duplicate skill",
				"A skill named '%s' already exists with id %d".formatted(existing.name(), existing.id()));
	}

	static CustomSkillRejectedException unknownParent(int parentId) {
		return new CustomSkillRejectedException(HttpStatus.UNPROCESSABLE_CONTENT, "Unknown parent skill",
				"No skill with id %d to use as the parent".formatted(parentId));
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		var problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}
}
