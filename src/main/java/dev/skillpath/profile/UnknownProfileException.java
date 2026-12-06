package dev.skillpath.profile;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** A profile id that does not exist. Rendered by Spring MVC as a 404 {@code ProblemDetail}. */
public class UnknownProfileException extends ErrorResponseException {

	public UnknownProfileException(long id) {
		super(HttpStatus.NOT_FOUND, problem(id), null);
	}

	private static ProblemDetail problem(long id) {
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No profile with id " + id);
		problem.setTitle("Unknown profile");
		problem.setProperty("profileId", id);
		return problem;
	}
}
