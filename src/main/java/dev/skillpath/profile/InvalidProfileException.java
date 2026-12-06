package dev.skillpath.profile;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * A profile that is well-formed but does not fit the skill graph: unknown skill ids, or the
 * same skill listed twice. Rendered as a 422 {@code ProblemDetail} listing every problem.
 */
public class InvalidProfileException extends ErrorResponseException {

	InvalidProfileException(List<String> errors) {
		super(HttpStatus.UNPROCESSABLE_CONTENT, problem(errors), null);
	}

	private static ProblemDetail problem(List<String> errors) {
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, String.join("; ", errors));
		problem.setTitle("Profile does not match the skill graph");
		problem.setProperty("errors", List.copyOf(errors));
		return problem;
	}
}
