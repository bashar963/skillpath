package dev.skillpath.skillgraph;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** A skill id that is not in the graph. Rendered by Spring MVC as a 404 {@code ProblemDetail}. */
public class UnknownSkillException extends ErrorResponseException {

	public UnknownSkillException(int id) {
		super(HttpStatus.NOT_FOUND, problem(id), null);
	}

	private static ProblemDetail problem(int id) {
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No skill with id " + id);
		problem.setTitle("Unknown skill");
		problem.setProperty("skillId", id);
		return problem;
	}
}
