package dev.skillpath.progress;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** Progress was asked for before the user accepted a path to follow: a 404 problem. */
public class NoPlanException extends ErrorResponseException {

	public NoPlanException(long profileId) {
		super(HttpStatus.NOT_FOUND, problem(profileId), null);
	}

	private static ProblemDetail problem(long profileId) {
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
				"Profile %d has not started a path yet: PUT /api/v1/profiles/%d/progress/plan to start one, or mark a step done."
						.formatted(profileId, profileId));
		problem.setTitle("No plan");
		problem.setProperty("profileId", profileId);
		return problem;
	}
}
